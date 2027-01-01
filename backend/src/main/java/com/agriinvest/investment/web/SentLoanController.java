package com.agriinvest.investment.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.investment.LoanService;
import com.agriinvest.investment.LoanSummary;
import com.agriinvest.investment.RepaymentSummary;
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

/** Prêt accordé par l'investisseur connecté, et ses remboursements. */
@RestController
@RequestMapping("/api/v1/investment-requests/{requestId}")
@PreAuthorize("hasRole('INVESTOR')")
class SentLoanController {

	private final LoanService loans;

	SentLoanController(LoanService loans) {
		this.loans = loans;
	}

	@GetMapping("/loan")
	LoanSummary read(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID requestId) {
		return loans.findSent(account.id(), requestId);
	}

	@GetMapping("/repayments")
	PageResponse<RepaymentSummary> list(@AuthenticationPrincipal AccountSummary account,
			@PathVariable UUID requestId,
			@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return loans.listSent(account.id(), requestId, page, size);
	}

	@PostMapping("/repayments/{id}/confirm")
	RepaymentSummary confirm(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID requestId,
			@PathVariable UUID id) {
		return loans.confirm(account.id(), requestId, id);
	}

	@PostMapping("/repayments/{id}/dispute")
	RepaymentSummary dispute(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID requestId,
			@PathVariable UUID id, @Valid @RequestBody DisputeRequest dispute) {
		return loans.dispute(account.id(), requestId, id, dispute.reason());
	}
}
