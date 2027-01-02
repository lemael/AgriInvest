package com.agriinvest.project.web;

import java.util.UUID;

import com.agriinvest.project.CatalogFilter;
import com.agriinvest.project.CatalogProject;
import com.agriinvest.project.ProjectCatalogService;
import com.agriinvest.shared.pagination.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Catalogue des besoins de financement, pour les investisseurs. */
@RestController
@RequestMapping("/api/v1/projects")
@PreAuthorize("hasRole('INVESTOR')")
class ProjectCatalogController {

	private final ProjectCatalogService catalog;

	ProjectCatalogController(ProjectCatalogService catalog) {
		this.catalog = catalog;
	}

	@GetMapping
	PageResponse<CatalogProject> search(@Valid @ModelAttribute @ParameterObject CatalogFilter filter,
			@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return catalog.search(filter, page, size);
	}

	@GetMapping("/{id}")
	CatalogProject read(@PathVariable UUID id) {
		return catalog.find(id);
	}
}
