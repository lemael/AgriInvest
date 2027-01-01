package com.agriinvest.investment.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.investment.InvestmentRequestDetails;
import com.agriinvest.investment.InvestmentRequestService;
import com.agriinvest.investment.InvestmentRequestSummary;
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

/** Demandes d'investissement de l'investisseur connecté. */
@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('INVESTOR')")
class InvestmentRequestController {

	private final InvestmentRequestService requests;

	InvestmentRequestController(InvestmentRequestService requests) {
		this.requests = requests;
	}

	@PostMapping("/projects/{projectId}/investment-requests")
	@ResponseStatus(HttpStatus.CREATED)
	InvestmentRequestSummary create(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID projectId,
			@Valid @RequestBody InvestmentRequestDetails details) {
		return requests.create(account.id(), projectId, details);
	}

	@GetMapping("/investors/me/investment-requests")
	PageResponse<InvestmentRequestSummary> list(@AuthenticationPrincipal AccountSummary account,
			@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return requests.list(account.id(), page, size);
	}

	@PostMapping("/investment-requests/{id}/cancel")
	InvestmentRequestSummary cancel(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id) {
		return requests.cancel(account.id(), id);
	}
}
