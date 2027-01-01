package com.agriinvest.investment.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.investment.DisbursementService;
import com.agriinvest.investment.DisbursementSummary;
import com.agriinvest.shared.pagination.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Versements que l'investisseur connecté a faits, tels que l'entreprise les a déclarés. */
@RestController
@RequestMapping("/api/v1/investment-requests/{requestId}/disbursements")
@PreAuthorize("hasRole('INVESTOR')")
class SentDisbursementController {

	private final DisbursementService disbursements;

	SentDisbursementController(DisbursementService disbursements) {
		this.disbursements = disbursements;
	}

	@GetMapping
	PageResponse<DisbursementSummary> list(@AuthenticationPrincipal AccountSummary account,
			@PathVariable UUID requestId,
			@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return disbursements.listSent(account.id(), requestId, page, size);
	}

	@PostMapping("/{id}/confirm")
	DisbursementSummary confirm(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID requestId,
			@PathVariable UUID id) {
		return disbursements.confirm(account.id(), requestId, id);
	}

	@PostMapping("/{id}/dispute")
	DisbursementSummary dispute(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID requestId,
			@PathVariable UUID id, @Valid @RequestBody DisputeRequest dispute) {
		return disbursements.dispute(account.id(), requestId, id, dispute.reason());
	}
}
