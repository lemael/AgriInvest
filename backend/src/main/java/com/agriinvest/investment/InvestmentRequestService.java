package com.agriinvest.investment;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.agriinvest.investment.domain.InvestmentRequest;
import com.agriinvest.investment.persistence.InvestmentRequestRepository;
import com.agriinvest.investor.InvestorService;
import com.agriinvest.project.ProjectCatalogService;
import com.agriinvest.project.ProjectReference;
import com.agriinvest.shared.exception.ConflictException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Demandes de l'investisseur connecté, qui doit avoir rempli son profil (ADR-0013). */
@Service
public class InvestmentRequestService {

	private static final Sort LATEST_FIRST = Sort.by("createdAt", "id").descending();

	private final InvestmentRequestRepository requests;
	private final InvestorService investors;
	private final ProjectCatalogService catalog;
	private final DisbursementService disbursements;

	InvestmentRequestService(InvestmentRequestRepository requests, InvestorService investors,
			ProjectCatalogService catalog, DisbursementService disbursements) {
		this.requests = requests;
		this.investors = investors;
		this.catalog = catalog;
		this.disbursements = disbursements;
	}

	public InvestmentRequestSummary create(UUID accountId, UUID projectId, InvestmentRequestDetails details) {
		var investorId = investors.findByAccount(accountId).id();
		var project = catalog.find(projectId);
		if (hasPendingRequest(investorId, projectId)) {
			throw alreadyPending();
		}
		var request = new InvestmentRequest(investorId, project, details.amount());
		try {
			requests.saveAndFlush(request);
		}
		catch (DataIntegrityViolationException exception) {
			if (!hasPendingRequest(investorId, projectId)) {
				throw exception;
			}
			// Une autre demande pour le même projet vient d'aboutir.
			throw alreadyPending();
		}
		return summary(request, new ProjectReference(projectId, project.details().title(), true),
				DisbursementTotals.NONE);
	}

	/** {@code REPEATABLE_READ} garantit que les demandes et les projets sont lus dans le même état de la base. */
	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	public PageResponse<InvestmentRequestSummary> list(UUID accountId, int page, int size) {
		var found = requests.findByInvestorId(investors.findByAccount(accountId).id(),
				PageRequest.of(page, size, LATEST_FIRST));
		var projectsById = catalog.findReferences(found.map(InvestmentRequest::getProjectId).toSet()).stream()
				.collect(Collectors.toMap(ProjectReference::id, Function.identity()));
		var totals = disbursements.totals(found.map(InvestmentRequest::getId).toList());
		return PageResponse.of(found, request -> summary(request, projectsById.get(request.getProjectId()),
				totals.getOrDefault(request.getId(), DisbursementTotals.NONE)));
	}

	@Transactional
	public InvestmentRequestSummary cancel(UUID accountId, UUID requestId) {
		var request = requests.findByIdAndInvestorId(requestId, investors.findByAccount(accountId).id()).orElseThrow(
				() -> new ResourceNotFoundException("investment-request-not-found", "Cette demande n'existe pas."));
		request.cancel();
		return summary(request, catalog.findReferences(List.of(request.getProjectId())).getFirst(),
				DisbursementTotals.NONE);
	}

	private boolean hasPendingRequest(UUID investorId, UUID projectId) {
		return requests.existsByInvestorIdAndProjectIdAndStatus(investorId, projectId, InvestmentRequestStatus.PENDING);
	}

	private static InvestmentRequestSummary summary(InvestmentRequest request, ProjectReference project,
			DisbursementTotals totals) {
		return new InvestmentRequestSummary(request.getId(), request.getAmount(), request.getCurrency(),
				request.getStatus(), request.getCreatedAt(), request.getCancelledAt(), request.getDecidedAt(),
				request.getRejectionReason(), request.getUnpaidAt(), totals, project);
	}

	private static ConflictException alreadyPending() {
		return new ConflictException("investment-request-already-pending",
				"Vous avez déjà une demande en attente pour ce projet.");
	}
}
