package com.agriinvest.investment.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.investment.InvestmentRequestStatus;
import com.agriinvest.investment.ReceivedRequest;
import com.agriinvest.investment.RequestDecisionService;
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

/** Demandes reçues pour un projet de l'entreprise connectée. */
@RestController
@RequestMapping("/api/v1/companies/me/projects/{projectId}/investment-requests")
@PreAuthorize("hasRole('COMPANY')")
class RequestDecisionController {

	private final RequestDecisionService decisions;

	RequestDecisionController(RequestDecisionService decisions) {
		this.decisions = decisions;
	}

	@GetMapping
	PageResponse<ReceivedRequest> list(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID projectId,
			@RequestParam(required = false) InvestmentRequestStatus status,
			@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return decisions.list(account.id(), projectId, status, page, size);
	}

	@PostMapping("/{id}/accept")
	ReceivedRequest accept(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID projectId,
			@PathVariable UUID id) {
		return decisions.accept(account.id(), projectId, id);
	}

	@PostMapping("/{id}/reject")
	ReceivedRequest reject(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID projectId,
			@PathVariable UUID id, @Valid @RequestBody InvestmentRejectionRequest rejection) {
		return decisions.reject(account.id(), projectId, id, rejection.reason());
	}

	@PostMapping("/{id}/mark-unpaid")
	ReceivedRequest markUnpaid(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID projectId,
			@PathVariable UUID id) {
		return decisions.markUnpaid(account.id(), projectId, id);
	}
}
