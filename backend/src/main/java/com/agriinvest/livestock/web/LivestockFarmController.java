package com.agriinvest.livestock.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.livestock.LivestockFarmDetails;
import com.agriinvest.livestock.LivestockFarmService;
import com.agriinvest.livestock.LivestockFarmSummary;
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

/** Élevages de l'entreprise connectée. */
@RestController
@RequestMapping("/api/v1/livestock-farms")
@PreAuthorize("hasRole('COMPANY')")
class LivestockFarmController {

	private final LivestockFarmService farms;

	LivestockFarmController(LivestockFarmService farms) {
		this.farms = farms;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	LivestockFarmSummary create(@AuthenticationPrincipal AccountSummary account,
			@Valid @RequestBody LivestockFarmDetails details) {
		return farms.create(account.id(), details);
	}

	@GetMapping
	PageResponse<LivestockFarmSummary> list(@AuthenticationPrincipal AccountSummary account,
			@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return farms.list(account.id(), page, size);
	}

	@GetMapping("/{id}")
	LivestockFarmSummary read(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id) {
		return farms.find(account.id(), id);
	}

	@PutMapping("/{id}")
	LivestockFarmSummary update(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id,
			@Valid @RequestBody LivestockFarmDetails details) {
		return farms.update(account.id(), id, details);
	}
}
