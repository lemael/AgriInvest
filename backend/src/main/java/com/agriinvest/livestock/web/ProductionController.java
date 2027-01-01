package com.agriinvest.livestock.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.livestock.ProductionDetails;
import com.agriinvest.livestock.ProductionRecordSummary;
import com.agriinvest.livestock.ProductionService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Production des lots de l'entreprise connectée. */
@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('COMPANY')")
class ProductionController {

	private final ProductionService production;

	ProductionController(ProductionService production) {
		this.production = production;
	}

	@PostMapping("/animal-batches/{batchId}/production-records")
	@ResponseStatus(HttpStatus.CREATED)
	ProductionRecordSummary record(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID batchId,
			@Valid @RequestBody ProductionDetails details) {
		return production.record(account.id(), batchId, details);
	}

	@GetMapping("/animal-batches/{batchId}/production-records")
	PageResponse<ProductionRecordSummary> list(@AuthenticationPrincipal AccountSummary account,
			@PathVariable UUID batchId, @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return production.list(account.id(), batchId, page, size);
	}

	@PostMapping("/production-records/{id}/cancel")
	ProductionRecordSummary cancel(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id) {
		return production.cancel(account.id(), id);
	}
}
