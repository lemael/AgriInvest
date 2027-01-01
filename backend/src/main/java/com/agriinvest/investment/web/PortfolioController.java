package com.agriinvest.investment.web;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.investment.Investment;
import com.agriinvest.investment.Portfolio;
import com.agriinvest.investment.PortfolioService;
import com.agriinvest.shared.pagination.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Portefeuille de l'investisseur connecté. */
@RestController
@RequestMapping("/api/v1/investors/me")
@PreAuthorize("hasRole('INVESTOR')")
class PortfolioController {

	private final PortfolioService portfolios;

	PortfolioController(PortfolioService portfolios) {
		this.portfolios = portfolios;
	}

	@GetMapping("/portfolio")
	Portfolio read(@AuthenticationPrincipal AccountSummary account) {
		return portfolios.summarize(account.id());
	}

	@GetMapping("/investments")
	PageResponse<Investment> list(@AuthenticationPrincipal AccountSummary account,
			@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return portfolios.list(account.id(), page, size);
	}
}
