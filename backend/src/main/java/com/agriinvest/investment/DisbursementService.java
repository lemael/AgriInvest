package com.agriinvest.investment;

import java.time.Clock;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.agriinvest.investment.domain.Disbursement;
import com.agriinvest.investment.domain.InvestmentRequest;
import com.agriinvest.investment.persistence.DisbursementRepository;
import com.agriinvest.investment.persistence.InvestmentRequestRepository;
import com.agriinvest.investor.InvestorService;
import com.agriinvest.project.ProjectService;
import com.agriinvest.shared.exception.BusinessRuleException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Versements faits hors de la plateforme (ADR-0003) : l'entreprise les déclare, l'investisseur les confirme.
 * Ils restent possibles si le projet est retiré ou si l'entreprise n'est plus vérifiée.
 */
@Service
public class DisbursementService {

	private static final Sort LATEST_FIRST = Sort.by("declaredAt", "id").descending();

	private final DisbursementRepository disbursements;
	private final InvestmentRequestRepository requests;
	private final InvestorService investors;
	private final ProjectService projects;
	private final Clock clock;

	DisbursementService(DisbursementRepository disbursements, InvestmentRequestRepository requests,
			InvestorService investors, ProjectService projects, Clock clock) {
		this.disbursements = disbursements;
		this.requests = requests;
		this.investors = investors;
		this.projects = projects;
		this.clock = clock;
	}

	/** Le projet est bloqué pour que des déclarations simultanées ne dépassent jamais le montant accepté. */
	@Transactional
	public DisbursementSummary declare(UUID companyAccountId, UUID projectId, UUID requestId,
			DisbursementDeclaration declaration) {
		projects.lock(companyAccountId, projectId);
		var request = loadReceived(projectId, requestId);
		request.requireAccepted();
		if (declaration.receivedOn().isBefore(request.getDecidedAt().atZone(clock.getZone()).toLocalDate())) {
			throw new BusinessRuleException("date-before-acceptance",
					"La date ne peut pas précéder l'acceptation de la demande.");
		}
		if (totals(requestId).total().add(declaration.amount()).compareTo(request.getAmount()) > 0) {
			throw new BusinessRuleException("amount-above-accepted",
					"Le total des versements ne peut pas dépasser le montant accepté.");
		}
		return summary(disbursements.save(new Disbursement(request, declaration)));
	}

	@Transactional
	public DisbursementSummary cancel(UUID companyAccountId, UUID projectId, UUID requestId, UUID disbursementId) {
		projects.find(companyAccountId, projectId);
		var disbursement = load(loadReceived(projectId, requestId), disbursementId);
		disbursement.cancel();
		return summary(disbursement);
	}

	@Transactional(readOnly = true)
	public PageResponse<DisbursementSummary> listReceived(UUID companyAccountId, UUID projectId, UUID requestId,
			int page, int size) {
		projects.find(companyAccountId, projectId);
		return list(loadReceived(projectId, requestId), page, size);
	}

	@Transactional
	public DisbursementSummary confirm(UUID investorAccountId, UUID requestId, UUID disbursementId) {
		var disbursement = load(loadSent(investorAccountId, requestId), disbursementId);
		disbursement.confirm();
		return summary(disbursement);
	}

	@Transactional
	public DisbursementSummary dispute(UUID investorAccountId, UUID requestId, UUID disbursementId, String reason) {
		var disbursement = load(loadSent(investorAccountId, requestId), disbursementId);
		disbursement.dispute(reason);
		return summary(disbursement);
	}

	@Transactional(readOnly = true)
	public PageResponse<DisbursementSummary> listSent(UUID investorAccountId, UUID requestId, int page, int size) {
		return list(loadSent(investorAccountId, requestId), page, size);
	}

	/** Une demande sans versement est absente du résultat. */
	Map<UUID, DisbursementTotals> totals(Collection<UUID> requestIds) {
		var totals = new HashMap<UUID, DisbursementTotals>();
		for (var total : disbursements.sumByRequestAndStatus(requestIds)) {
			totals.put(total.getRequestId(), totals.getOrDefault(total.getRequestId(), DisbursementTotals.NONE)
					.add(total.getStatus(), total.getAmount()));
		}
		return totals;
	}

	DisbursementTotals totals(UUID requestId) {
		return totals(List.of(requestId)).getOrDefault(requestId, DisbursementTotals.NONE);
	}

	private PageResponse<DisbursementSummary> list(InvestmentRequest request, int page, int size) {
		return PageResponse.of(disbursements.findByRequestId(request.getId(), PageRequest.of(page, size, LATEST_FIRST)),
				DisbursementService::summary);
	}

	/** Le projet doit déjà être vérifié comme appartenant à l'entreprise. */
	private InvestmentRequest loadReceived(UUID projectId, UUID requestId) {
		return requests.findByIdAndProjectId(requestId, projectId).orElseThrow(DisbursementService::requestNotFound);
	}

	private InvestmentRequest loadSent(UUID investorAccountId, UUID requestId) {
		return requests.findByIdAndInvestorId(requestId, investors.findByAccount(investorAccountId).id())
				.orElseThrow(DisbursementService::requestNotFound);
	}

	private Disbursement load(InvestmentRequest request, UUID disbursementId) {
		return disbursements.findByIdAndRequestId(disbursementId, request.getId()).orElseThrow(
				() -> new ResourceNotFoundException("disbursement-not-found", "Ce versement n'existe pas."));
	}

	private static ResourceNotFoundException requestNotFound() {
		return new ResourceNotFoundException("investment-request-not-found", "Cette demande n'existe pas.");
	}

	private static DisbursementSummary summary(Disbursement disbursement) {
		return new DisbursementSummary(disbursement.getId(), disbursement.getAmount(), disbursement.getCurrency(),
				disbursement.getReceivedOn(), disbursement.getStatus(), disbursement.getDeclaredAt(),
				disbursement.getAnsweredAt(), disbursement.getDisputeReason());
	}
}
