package com.agriinvest.livestock.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.livestock.LivestockSaleService;
import com.agriinvest.livestock.LivestockSaleSummary;
import com.agriinvest.livestock.SaleDetails;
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

/** Ventes des élevages de l'entreprise connectée. */
@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('COMPANY')")
class LivestockSaleController {

	private final LivestockSaleService sales;

	LivestockSaleController(LivestockSaleService sales) {
		this.sales = sales;
	}

	@PostMapping("/livestock-farms/{farmId}/livestock-sales")
	@ResponseStatus(HttpStatus.CREATED)
	LivestockSaleSummary record(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID farmId,
			@Valid @RequestBody SaleDetails details) {
		return sales.record(account.id(), farmId, details);
	}

	@GetMapping("/livestock-farms/{farmId}/livestock-sales")
	PageResponse<LivestockSaleSummary> list(@AuthenticationPrincipal AccountSummary account,
			@PathVariable UUID farmId, @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return sales.list(account.id(), farmId, page, size);
	}

	@PostMapping("/livestock-sales/{id}/cancel")
	LivestockSaleSummary cancel(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id) {
		return sales.cancel(account.id(), id);
	}
}
