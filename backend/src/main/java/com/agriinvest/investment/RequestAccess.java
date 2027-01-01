package com.agriinvest.investment;

import java.util.UUID;

import com.agriinvest.investment.domain.InvestmentRequest;
import com.agriinvest.investment.persistence.InvestmentRequestRepository;
import com.agriinvest.investor.InvestorService;
import com.agriinvest.project.ProjectService;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Component;

/** Retrouve une demande seulement si elle appartient au compte connecté. À utiliser dans une transaction. */
@Component
class RequestAccess {

	private final InvestmentRequestRepository requests;
	private final InvestorService investors;
	private final ProjectService projects;

	RequestAccess(InvestmentRequestRepository requests, InvestorService investors, ProjectService projects) {
		this.requests = requests;
		this.investors = investors;
		this.projects = projects;
	}

	/** Demande reçue par l'entreprise. */
	InvestmentRequest received(UUID companyAccountId, UUID projectId, UUID requestId) {
		projects.find(companyAccountId, projectId);
		return load(projectId, requestId);
	}

	/**
	 * Bloque le projet avant de lire la demande : les totaux et le statut ne peuvent plus changer par une autre
	 * action de l'entreprise avant la fin de la transaction.
	 */
	InvestmentRequest receivedLocked(UUID companyAccountId, UUID projectId, UUID requestId) {
		projects.lock(companyAccountId, projectId);
		return load(projectId, requestId);
	}

	/** Demande envoyée par l'investisseur. */
	InvestmentRequest sent(UUID investorAccountId, UUID requestId) {
		return requests.findByIdAndInvestorId(requestId, investors.findByAccount(investorAccountId).id())
				.orElseThrow(RequestAccess::notFound);
	}

	private InvestmentRequest load(UUID projectId, UUID requestId) {
		return requests.findByIdAndProjectId(requestId, projectId).orElseThrow(RequestAccess::notFound);
	}

	private static ResourceNotFoundException notFound() {
		return new ResourceNotFoundException("investment-request-not-found", "Cette demande n'existe pas.");
	}
}
