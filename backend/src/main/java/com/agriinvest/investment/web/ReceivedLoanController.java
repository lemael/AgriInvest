package com.agriinvest.investment.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.investment.LoanService;
import com.agriinvest.investment.LoanSummary;
import com.agriinvest.investment.RepaymentDeclaration;
import com.agriinvest.investment.RepaymentSummary;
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

/** Prêt reçu par l'entreprise connectée, et ses remboursements. */
@RestController
@RequestMapping("/api/v1/companies/me/projects/{projectId}/investment-requests/{requestId}")
@PreAuthorize("hasRole('COMPANY')")
class ReceivedLoanController {

	private final LoanService loans;

	ReceivedLoanController(LoanService loans) {
		this.loans = loans;
	}

	@PostMapping("/close-disbursements")
	@ResponseStatus(HttpStatus.CREATED)
	LoanSummary start(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID projectId,
			@PathVariable UUID requestId) {
		return loans.start(account.id(), projectId, requestId);
	}

	@GetMapping("/loan")
	LoanSummary read(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID projectId,
			@PathVariable UUID requestId) {
		return loans.findReceived(account.id(), projectId, requestId);
	}

	@PostMapping("/repayments")
	@ResponseStatus(HttpStatus.CREATED)
	RepaymentSummary declare(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID projectId,
			@PathVariable UUID requestId, @Valid @RequestBody RepaymentDeclaration declaration) {
		return loans.declare(account.id(), projectId, requestId, declaration);
	}

	@GetMapping("/repayments")
	PageResponse<RepaymentSummary> list(@AuthenticationPrincipal AccountSummary account,
			@PathVariable UUID projectId, @PathVariable UUID requestId,
			@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return loans.listReceived(account.id(), projectId, requestId, page, size);
	}

	@PostMapping("/repayments/{id}/cancel")
	RepaymentSummary cancel(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID projectId,
			@PathVariable UUID requestId, @PathVariable UUID id) {
		return loans.cancel(account.id(), projectId, requestId, id);
	}
}
