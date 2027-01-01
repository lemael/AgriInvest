package com.agriinvest.project;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.agriinvest.company.CompanyReference;
import com.agriinvest.company.CompanyService;
import com.agriinvest.company.VerifiedCompany;
import com.agriinvest.project.domain.Project;
import com.agriinvest.project.persistence.ProjectRepository;
import com.agriinvest.project.persistence.PublishedProjects;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Projets visibles par les investisseurs : publiés, et dont l'entreprise est vérifiée au moment de la lecture.
 * {@code REPEATABLE_READ} garantit que les projets et les entreprises sont lus dans le même état de la base.
 */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ProjectCatalogService {

	private static final Sort LATEST_FIRST = Sort.by("publishedAt", "id").descending();

	private final ProjectRepository projects;
	private final CompanyService companies;

	ProjectCatalogService(ProjectRepository projects, CompanyService companies) {
		this.projects = projects;
		this.companies = companies;
	}

	public PageResponse<CatalogProject> search(CatalogFilter filter, int page, int size) {
		var companyIds = companies.findVerifiedIds(filter.sector(), filter.region());
		var found = projects.findAll(PublishedProjects.matching(filter, companyIds),
				PageRequest.of(page, size, LATEST_FIRST));
		var companiesById = companies.findVerified(found.map(Project::getCompanyId).toSet()).stream()
				.collect(Collectors.toMap(VerifiedCompany::id, Function.identity()));
		return PageResponse.of(found, project -> catalogProject(project, companiesById.get(project.getCompanyId())));
	}

	public CatalogProject find(UUID projectId) {
		return projects.findByIdAndStatus(projectId, ProjectStatus.PUBLISHED)
				.flatMap(project -> companies.findVerified(List.of(project.getCompanyId())).stream().findFirst()
						.map(company -> catalogProject(project, company)))
				.orElseThrow(() -> new ResourceNotFoundException("project-not-found", "Ce projet n'existe pas."));
	}

	/**
	 * Titre et disponibilité de projets, même retirés. À n'utiliser que pour des projets
	 * auxquels l'investisseur est déjà lié : aucun contrôle d'accès n'est fait ici.
	 */
	public List<ProjectReference> findReferences(Collection<UUID> projectIds) {
		var found = projects.findAllById(projectIds);
		var verifiedCompanyIds = companies.findVerified(found.stream().map(Project::getCompanyId).toList()).stream()
				.map(VerifiedCompany::id).collect(Collectors.toSet());
		return found.stream().map(project -> new ProjectReference(project.getId(), project.getDetails().title(),
				project.getStatus() == ProjectStatus.PUBLISHED && verifiedCompanyIds.contains(project.getCompanyId())))
				.toList();
	}

	/** Projets avec leur entreprise, même retirés ou plus vérifiés. Réservé aux projets que l'investisseur a financés. */
	public List<FundedProject> findFunded(Collection<UUID> projectIds) {
		var found = projects.findAllById(projectIds);
		var companiesById = companies.findReferences(found.stream().map(Project::getCompanyId).toList()).stream()
				.collect(Collectors.toMap(CompanyReference::id, Function.identity()));
		return found.stream().map(project -> {
			var company = companiesById.get(project.getCompanyId());
			return new FundedProject(project.getId(), project.getDetails().title(),
					project.getStatus() == ProjectStatus.PUBLISHED && company.verified(), company);
		}).toList();
	}

	private static CatalogProject catalogProject(Project project, VerifiedCompany company) {
		return new CatalogProject(project.getId(), project.getDetails(), project.getFundingNeed(),
				project.getPublishedAt(), company);
	}
}
