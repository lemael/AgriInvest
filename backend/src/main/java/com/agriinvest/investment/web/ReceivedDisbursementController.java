package com.agriinvest.investment.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.investment.DisbursementDeclaration;
import com.agriinvest.investment.DisbursementService;
import com.agriinvest.investment.DisbursementSummary;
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

/** Versements reçus par l'entreprise connectée, pour une demande qu'elle a acceptée. */
@RestController
@RequestMapping("/api/v1/companies/me/projects/{projectId}/investment-requests/{requestId}/disbursements")
@PreAuthorize("hasRole('COMPANY')")
class ReceivedDisbursementController {

	private final DisbursementService disbursements;

	ReceivedDisbursementController(DisbursementService disbursements) {
		this.disbursements = disbursements;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	DisbursementSummary declare(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID projectId,
			@PathVariable UUID requestId, @Valid @RequestBody DisbursementDeclaration declaration) {
		return disbursements.declare(account.id(), projectId, requestId, declaration);
	}

	@GetMapping
	PageResponse<DisbursementSummary> list(@AuthenticationPrincipal AccountSummary account,
			@PathVariable UUID projectId, @PathVariable UUID requestId,
			@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return disbursements.listReceived(account.id(), projectId, requestId, page, size);
	}

	@PostMapping("/{id}/cancel")
	DisbursementSummary cancel(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID projectId,
			@PathVariable UUID requestId, @PathVariable UUID id) {
		return disbursements.cancel(account.id(), projectId, requestId, id);
	}
}
