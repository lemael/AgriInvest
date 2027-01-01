package com.agriinvest.investment;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.agriinvest.investment.domain.InvestmentRequest;
import com.agriinvest.investment.domain.Loan;
import com.agriinvest.investment.domain.Repayment;
import com.agriinvest.investment.persistence.LoanRepository;
import com.agriinvest.investment.persistence.RepaymentRepository;
import com.agriinvest.project.ProjectService;
import com.agriinvest.shared.exception.BusinessRuleException;
import com.agriinvest.shared.exception.ConflictException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prêts et remboursements faits hors de la plateforme (ADR-0003) : l'entreprise les déclare, l'investisseur
 * les confirme. Ils continuent si le projet est retiré ou si l'entreprise n'est plus vérifiée.
 */
@Service
public class LoanService {

	private static final Sort LATEST_FIRST = Sort.by("declaredAt", "id").descending();

	private final LoanRepository loans;
	private final RepaymentRepository repayments;
	private final RequestAccess requests;
	private final DisbursementService disbursements;
	private final ProjectService projects;
	private final Clock clock;

	LoanService(LoanRepository loans, RepaymentRepository repayments, RequestAccess requests,
			DisbursementService disbursements, ProjectService projects, Clock clock) {
		this.loans = loans;
		this.repayments = repayments;
		this.requests = requests;
		this.disbursements = disbursements;
		this.projects = projects;
		this.clock = clock;
	}

	/** Clôture les versements : le prêt commence aujourd'hui, et l'argent jamais versé revient au projet. */
	@Transactional
	public LoanSummary start(UUID companyAccountId, UUID projectId, UUID requestId) {
		var request = requests.receivedLocked(companyAccountId, projectId, requestId);
		request.lend();
		var received = disbursements.totals(requestId);
		if (received.unconfirmed().signum() > 0) {
			throw new ConflictException("disbursement-unanswered",
					"Un versement n'est pas encore confirmé ou annulé.");
		}
		if (received.confirmed().signum() == 0) {
			throw new ConflictException("no-confirmed-disbursement", "Aucun versement n'est confirmé.");
		}
		projects.release(companyAccountId, projectId, request.getAmount().subtract(received.confirmed()));
		var terms = projects.find(companyAccountId, projectId).fundingNeed().details();
		return summary(loans.save(new Loan(requestId, received.confirmed(), request.getCurrency(), terms, today())));
	}

	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	public LoanSummary findReceived(UUID companyAccountId, UUID projectId, UUID requestId) {
		return summary(loan(requests.received(companyAccountId, projectId, requestId)));
	}

	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	public LoanSummary findSent(UUID investorAccountId, UUID requestId) {
		return summary(loan(requests.sent(investorAccountId, requestId)));
	}

	/** Le projet est bloqué pour que des déclarations simultanées ne dépassent jamais le total à rembourser. */
	@Transactional
	public RepaymentSummary declare(UUID companyAccountId, UUID projectId, UUID requestId,
			RepaymentDeclaration declaration) {
		var loan = loan(requests.receivedLocked(companyAccountId, projectId, requestId));
		if (declaration.repaidOn().isBefore(loan.getStartedOn())) {
			throw new BusinessRuleException("date-before-loan", "La date ne peut pas précéder le début du prêt.");
		}
		if (totals(loan).total().add(declaration.amount()).compareTo(loan.getTotalToRepay()) > 0) {
			throw new BusinessRuleException("amount-above-remaining",
					"Le total des remboursements ne peut pas dépasser la somme à rembourser.");
		}
		return summary(repayments.save(new Repayment(loan, declaration)));
	}

	@Transactional
	public RepaymentSummary cancel(UUID companyAccountId, UUID projectId, UUID requestId, UUID repaymentId) {
		var repayment = load(requests.received(companyAccountId, projectId, requestId), repaymentId);
		repayment.cancel();
		return summary(repayment);
	}

	@Transactional
	public RepaymentSummary confirm(UUID investorAccountId, UUID requestId, UUID repaymentId) {
		var repayment = load(requests.sent(investorAccountId, requestId), repaymentId);
		repayment.confirm();
		return summary(repayment);
	}

	@Transactional
	public RepaymentSummary dispute(UUID investorAccountId, UUID requestId, UUID repaymentId, String reason) {
		var repayment = load(requests.sent(investorAccountId, requestId), repaymentId);
		repayment.dispute(reason);
		return summary(repayment);
	}

	@Transactional(readOnly = true)
	public PageResponse<RepaymentSummary> listReceived(UUID companyAccountId, UUID projectId, UUID requestId, int page,
			int size) {
		return list(requests.received(companyAccountId, projectId, requestId), page, size);
	}

	@Transactional(readOnly = true)
	public PageResponse<RepaymentSummary> listSent(UUID investorAccountId, UUID requestId, int page, int size) {
		return list(requests.sent(investorAccountId, requestId), page, size);
	}

	private PageResponse<RepaymentSummary> list(InvestmentRequest request, int page, int size) {
		return PageResponse.of(repayments.findByRequestId(request.getId(), PageRequest.of(page, size, LATEST_FIRST)),
				LoanService::summary);
	}

	private Loan loan(InvestmentRequest request) {
		return loans.findByRequestId(request.getId()).orElseThrow(
				() -> new ResourceNotFoundException("loan-not-found", "Le prêt n'a pas encore commencé."));
	}

	private Repayment load(InvestmentRequest request, UUID repaymentId) {
		return repayments.findByIdAndRequestId(repaymentId, request.getId()).orElseThrow(
				() -> new ResourceNotFoundException("repayment-not-found", "Ce remboursement n'existe pas."));
	}

	private PaymentTotals totals(Loan loan) {
		return PaymentTotals.byRequest(repayments.sumByRequestAndStatus(List.of(loan.getRequestId())))
				.getOrDefault(loan.getRequestId(), PaymentTotals.NONE);
	}

	/** Date du jour au Cameroun. */
	private LocalDate today() {
		return LocalDate.now(clock);
	}

	private LoanSummary summary(Loan loan) {
		var totals = totals(loan);
		var today = today();
		return new LoanSummary(loan.getPrincipal(), loan.getTotalToRepay().subtract(loan.getPrincipal()),
				loan.getTotalToRepay(), loan.getCurrency(), loan.getInterestRatePercent(), loan.getDurationMonths(),
				loan.getRepaymentMode(), loan.getStartedOn(), loan.status(totals.confirmed(), today), totals,
				loan.getTotalToRepay().subtract(totals.confirmed()), loan.schedule(totals.confirmed(), today));
	}

	private static RepaymentSummary summary(Repayment repayment) {
		return new RepaymentSummary(repayment.getId(), repayment.getAmount(), repayment.getCurrency(),
				repayment.getRepaidOn(), repayment.getStatus(), repayment.getDeclaredAt(), repayment.getAnsweredAt(),
				repayment.getDisputeReason());
	}
}
