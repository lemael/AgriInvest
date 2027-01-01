package com.agriinvest.project;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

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

	private static CatalogProject catalogProject(Project project, VerifiedCompany company) {
		return new CatalogProject(project.getId(), project.getDetails(), project.getFundingNeed(),
				project.getPublishedAt(), company);
	}
}
