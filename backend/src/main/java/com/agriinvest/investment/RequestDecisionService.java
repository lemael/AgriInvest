package com.agriinvest.investment;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.agriinvest.investment.domain.InvestmentRequest;
import com.agriinvest.investment.persistence.InvestmentRequestRepository;
import com.agriinvest.investor.InvestorIdentity;
import com.agriinvest.investor.InvestorService;
import com.agriinvest.project.ProjectService;
import com.agriinvest.shared.exception.ConflictException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Demandes reçues par l'entreprise connectée pour un de ses projets. */
@Service
public class RequestDecisionService {

	private static final Sort LATEST_FIRST = Sort.by("createdAt", "id").descending();

	/** Une demande annulée par l'investisseur n'est plus montrée à l'entreprise. */
	private static final Set<InvestmentRequestStatus> VISIBLE = EnumSet.complementOf(
			EnumSet.of(InvestmentRequestStatus.CANCELLED));

	private final InvestmentRequestRepository requests;
	private final InvestorService investors;
	private final ProjectService projects;
	private final DisbursementService disbursements;

	RequestDecisionService(InvestmentRequestRepository requests, InvestorService investors, ProjectService projects,
			DisbursementService disbursements) {
		this.requests = requests;
		this.investors = investors;
		this.projects = projects;
		this.disbursements = disbursements;
	}

	/**
	 * {@code status} vaut {@code null} pour toutes les demandes.
	 * {@code REPEATABLE_READ} garantit que les demandes et les investisseurs sont lus dans le même état de la base.
	 */
	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	public PageResponse<ReceivedRequest> list(UUID accountId, UUID projectId, InvestmentRequestStatus status, int page,
			int size) {
		projects.find(accountId, projectId);
		var statuses = VISIBLE.stream().filter(visible -> status == null || visible == status).toList();
		var found = requests.findByProjectIdAndStatusIn(projectId, statuses, PageRequest.of(page, size, LATEST_FIRST));
		var investorsById = investors.findIdentities(found.map(InvestmentRequest::getInvestorId).toSet()).stream()
				.collect(Collectors.toMap(InvestorIdentity::id, Function.identity()));
		var totals = disbursements.totals(found.map(InvestmentRequest::getId).toList());
		return PageResponse.of(found, request -> received(request, investorsById.get(request.getInvestorId()),
				totals.getOrDefault(request.getId(), DisbursementTotals.NONE)));
	}

	/** Accepte le montant entier. */
	@Transactional
	public ReceivedRequest accept(UUID accountId, UUID projectId, UUID requestId) {
		projects.lock(accountId, projectId);
		var request = load(projectId, requestId);
		request.accept();
		projects.fund(accountId, projectId, request.getAmount());
		return received(request);
	}

	/** Reste possible si le projet est retiré ou si l'entreprise n'est plus vérifiée. */
	@Transactional
	public ReceivedRequest reject(UUID accountId, UUID projectId, UUID requestId, String reason) {
		projects.find(accountId, projectId);
		var request = load(projectId, requestId);
		request.reject(reason);
		return received(request);
	}

	/** L'argent n'est jamais arrivé : le montant redevient disponible pour d'autres investisseurs. */
	@Transactional
	public ReceivedRequest markUnpaid(UUID accountId, UUID projectId, UUID requestId) {
		projects.lock(accountId, projectId);
		var request = load(projectId, requestId);
		request.markUnpaid();
		if (disbursements.totals(requestId).total().signum() > 0) {
			throw new ConflictException("disbursement-exists",
					"Un versement est déclaré pour cette demande. Annulez-le d'abord s'il est faux.");
		}
		projects.release(accountId, projectId, request.getAmount());
		return received(request);
	}

	private InvestmentRequest load(UUID projectId, UUID requestId) {
		return requests.findByIdAndProjectId(requestId, projectId).orElseThrow(
				() -> new ResourceNotFoundException("investment-request-not-found", "Cette demande n'existe pas."));
	}

	private ReceivedRequest received(InvestmentRequest request) {
		return received(request, investors.findIdentities(List.of(request.getInvestorId())).getFirst(),
				disbursements.totals(request.getId()));
	}

	private static ReceivedRequest received(InvestmentRequest request, InvestorIdentity investor,
			DisbursementTotals totals) {
		return new ReceivedRequest(request.getId(), request.getAmount(), request.getCurrency(), request.getStatus(),
				request.getCreatedAt(), request.getDecidedAt(), request.getRejectionReason(),
				request.getUnpaidAt(), totals,
				RequestingInvestor.of(investor, request.getStatus()));
	}
}
