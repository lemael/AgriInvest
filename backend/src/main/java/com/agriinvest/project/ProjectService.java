package com.agriinvest.project;

import java.math.BigDecimal;
import java.util.UUID;

import com.agriinvest.company.CompanyService;
import com.agriinvest.company.VerificationStatus;
import com.agriinvest.project.domain.Project;
import com.agriinvest.project.persistence.ProjectRepository;
import com.agriinvest.shared.exception.BusinessRuleException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Projets de l'entreprise connectée. */
@Service
public class ProjectService {

	private static final Sort LATEST_FIRST = Sort.by("createdAt", "id").descending();

	private final ProjectRepository projects;
	private final CompanyService companies;

	ProjectService(ProjectRepository projects, CompanyService companies) {
		this.projects = projects;
		this.companies = companies;
	}

	@Transactional
	public ProjectSummary create(UUID accountId, ProjectDetails details) {
		var companyId = companies.findByAccount(accountId).id();
		return summary(projects.save(new Project(companyId, details)));
	}

	@Transactional(readOnly = true)
	public PageResponse<ProjectSummary> list(UUID accountId, int page, int size) {
		var companyId = companies.findByAccount(accountId).id();
		return PageResponse.of(projects.findByCompanyId(companyId, PageRequest.of(page, size, LATEST_FIRST)),
				ProjectService::summary);
	}

	@Transactional(readOnly = true)
	public ProjectSummary find(UUID accountId, UUID projectId) {
		return summary(load(accountId, projectId));
	}

	@Transactional
	public ProjectSummary update(UUID accountId, UUID projectId, ProjectDetails details) {
		var project = load(accountId, projectId);
		project.update(details);
		return summary(project);
	}

	@Transactional
	public ProjectSummary setFundingNeed(UUID accountId, UUID projectId, FundingNeedDetails need) {
		var project = load(accountId, projectId);
		project.setFundingNeed(need);
		return summary(project);
	}

	@Transactional
	public ProjectSummary publish(UUID accountId, UUID projectId) {
		var project = load(accountId, projectId);
		if (companies.findByAccount(accountId).verificationStatus() != VerificationStatus.VERIFIED) {
			throw new BusinessRuleException("company-not-verified",
					"Votre entreprise doit être vérifiée avant de publier un projet.");
		}
		project.publish();
		return summary(project);
	}

	@Transactional
	public ProjectSummary withdraw(UUID accountId, UUID projectId) {
		var project = load(accountId, projectId);
		project.withdraw();
		return summary(project);
	}

	/**
	 * Bloque un projet jusqu'à la fin de la transaction. À appeler avant de lire une demande à accepter,
	 * pour que deux acceptations simultanées ne dépassent jamais le montant recherché.
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public void lock(UUID accountId, UUID projectId) {
		projects.lockByIdAndCompanyId(projectId, companies.findByAccount(accountId).id())
				.orElseThrow(ProjectService::projectNotFound);
	}

	/** Retire un montant accepté du reste à financer. Le projet doit déjà être bloqué avec {@link #lock}. */
	@Transactional(propagation = Propagation.MANDATORY)
	public void fund(UUID accountId, UUID projectId, BigDecimal amount) {
		var project = load(accountId, projectId);
		if (companies.findByAccount(accountId).verificationStatus() != VerificationStatus.VERIFIED) {
			throw new BusinessRuleException("company-not-verified",
					"Votre entreprise doit être vérifiée pour accepter une demande.");
		}
		project.fund(amount);
	}

	/** Rend un montant accepté au reste à financer. Le projet doit déjà être bloqué avec {@link #lock}. */
	@Transactional(propagation = Propagation.MANDATORY)
	public void release(UUID accountId, UUID projectId, BigDecimal amount) {
		load(accountId, projectId).release(amount);
	}

	private Project load(UUID accountId, UUID projectId) {
		return projects.findByIdAndCompanyId(projectId, companies.findByAccount(accountId).id())
				.orElseThrow(ProjectService::projectNotFound);
	}

	private static ResourceNotFoundException projectNotFound() {
		return new ResourceNotFoundException("project-not-found", "Ce projet n'existe pas.");
	}

	private static ProjectSummary summary(Project project) {
		return new ProjectSummary(project.getId(), project.getStatus(), project.getDetails(), project.getFundingNeed(),
				project.getPublishedAt(), project.getWithdrawnAt());
	}
}
