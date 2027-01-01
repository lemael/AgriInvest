package com.agriinvest.livestock.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.livestock.AnimalBatchDetails;
import com.agriinvest.livestock.AnimalBatchService;
import com.agriinvest.livestock.AnimalBatchSummary;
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

/** Lots d'animaux de l'entreprise connectée. */
@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('COMPANY')")
class AnimalBatchController {

	private final AnimalBatchService batches;

	AnimalBatchController(AnimalBatchService batches) {
		this.batches = batches;
	}

	@PostMapping("/livestock-farms/{farmId}/animal-batches")
	@ResponseStatus(HttpStatus.CREATED)
	AnimalBatchSummary create(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID farmId,
			@Valid @RequestBody AnimalBatchDetails details) {
		return batches.create(account.id(), farmId, details);
	}

	@GetMapping("/livestock-farms/{farmId}/animal-batches")
	PageResponse<AnimalBatchSummary> list(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID farmId,
			@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return batches.list(account.id(), farmId, page, size);
	}

	@GetMapping("/animal-batches/{id}")
	AnimalBatchSummary read(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id) {
		return batches.find(account.id(), id);
	}

	@PutMapping("/animal-batches/{id}")
	AnimalBatchSummary update(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id,
			@Valid @RequestBody AnimalBatchDetails details) {
		return batches.update(account.id(), id, details);
	}
}
