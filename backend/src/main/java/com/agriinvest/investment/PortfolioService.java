package com.agriinvest.investment;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.agriinvest.investment.domain.InvestmentRequest;
import com.agriinvest.investment.domain.Loan;
import com.agriinvest.investment.persistence.InvestmentRequestRepository;
import com.agriinvest.investment.persistence.LoanRepository;
import com.agriinvest.investment.persistence.RepaymentRepository;
import com.agriinvest.investor.InvestorService;
import com.agriinvest.project.FundedProject;
import com.agriinvest.project.ProjectCatalogService;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Argent prêté par l'investisseur connecté. {@code REPEATABLE_READ} garantit que les montants sont tous lus dans
 * le même état de la base.
 */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class PortfolioService {

	private static final Sort LATEST_FIRST = Sort.by("decidedAt", "id").descending();

	private final InvestmentRequestRepository requests;
	private final LoanRepository loans;
	private final RepaymentRepository repayments;
	private final DisbursementService disbursements;
	private final InvestorService investors;
	private final ProjectCatalogService catalog;
	private final Clock clock;

	PortfolioService(InvestmentRequestRepository requests, LoanRepository loans, RepaymentRepository repayments,
			DisbursementService disbursements, InvestorService investors, ProjectCatalogService catalog, Clock clock) {
		this.requests = requests;
		this.loans = loans;
		this.repayments = repayments;
		this.disbursements = disbursements;
		this.investors = investors;
		this.catalog = catalog;
		this.clock = clock;
	}

	public Portfolio summarize(UUID accountId) {
		var found = find(accountId, Pageable.unpaged());
		return Portfolio.of(found.map(investments(found.getContent())).toList());
	}

	public PageResponse<Investment> list(UUID accountId, int page, int size) {
		var found = find(accountId, PageRequest.of(page, size, LATEST_FIRST));
		return PageResponse.of(found, investments(found.getContent()));
	}

	private Page<InvestmentRequest> find(UUID accountId, Pageable page) {
		return requests.findFunded(investors.findByAccount(accountId).id(), page);
	}

	/** Lit en une fois tout ce qui concerne ces demandes. */
	private Function<InvestmentRequest, Investment> investments(List<InvestmentRequest> found) {
		var ids = found.stream().map(InvestmentRequest::getId).toList();
		var lent = disbursements.totals(ids);
		var repaid = PaymentTotals.byRequest(repayments.sumByRequestAndStatus(ids));
		var loansByRequest = loans.findByRequestIdIn(ids).stream()
				.collect(Collectors.toMap(Loan::getRequestId, Function.identity()));
		var projectsById = catalog.findFunded(found.stream().map(InvestmentRequest::getProjectId).distinct().toList())
				.stream().collect(Collectors.toMap(FundedProject::id, Function.identity()));
		var today = LocalDate.now(clock);
		return request -> {
			var loan = loansByRequest.get(request.getId());
			return new Investment(request.getId(), projectsById.get(request.getProjectId()),
					lent.get(request.getId()).confirmed(), request.getCurrency(), loan == null ? null
							: progress(loan, repaid.getOrDefault(request.getId(), PaymentTotals.NONE), today));
		};
	}

	private static LoanProgress progress(Loan loan, PaymentTotals repaid, LocalDate today) {
		var confirmed = repaid.confirmed();
		var next = loan.schedule(confirmed, today).stream()
				.filter(installment -> installment.paid().compareTo(installment.amount()) < 0).findFirst().orElse(null);
		return new LoanProgress(loan.status(confirmed, today), loan.getStartedOn(), loan.getTotalToRepay(), repaid,
				loan.getTotalToRepay().subtract(confirmed), loan.overdue(confirmed, today), loan.gain(confirmed), next);
	}
}
