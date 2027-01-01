package com.agriinvest.project.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.project.FundingNeedDetails;
import com.agriinvest.project.ProjectDetails;
import com.agriinvest.project.ProjectService;
import com.agriinvest.project.ProjectSummary;
import com.agriinvest.shared.pagination.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Projets de l'entreprise connectée. */
@RestController
@RequestMapping("/api/v1/companies/me/projects")
@PreAuthorize("hasRole('COMPANY')")
class ProjectController {

	private final ProjectService projects;

	ProjectController(ProjectService projects) {
		this.projects = projects;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	ProjectSummary create(@AuthenticationPrincipal AccountSummary account, @Valid @RequestBody ProjectDetails details) {
		return projects.create(account.id(), details);
	}

	@GetMapping
	PageResponse<ProjectSummary> list(@AuthenticationPrincipal AccountSummary account,
			@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return projects.list(account.id(), page, size);
	}

	@GetMapping("/{id}")
	ProjectSummary read(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id) {
		return projects.find(account.id(), id);
	}

	@PutMapping("/{id}")
	ProjectSummary update(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id,
			@Valid @RequestBody ProjectDetails details) {
		return projects.update(account.id(), id, details);
	}

	@PutMapping("/{id}/funding-need")
	ProjectSummary setFundingNeed(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id,
			@Valid @RequestBody FundingNeedDetails need) {
		return projects.setFundingNeed(account.id(), id, need);
	}

	@PostMapping("/{id}/publish")
	ProjectSummary publish(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id) {
		return projects.publish(account.id(), id);
	}

	@PostMapping("/{id}/withdraw")
	ProjectSummary withdraw(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id) {
		return projects.withdraw(account.id(), id);
	}
}
