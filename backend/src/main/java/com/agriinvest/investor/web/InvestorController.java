package com.agriinvest.investor.web;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.investor.InvestorDetails;
import com.agriinvest.investor.InvestorProfile;
import com.agriinvest.investor.InvestorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Profil de l'investisseur connecté. */
@RestController
@RequestMapping("/api/v1/investors")
@PreAuthorize("hasRole('INVESTOR')")
class InvestorController {

	private final InvestorService investors;

	InvestorController(InvestorService investors) {
		this.investors = investors;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	InvestorProfile create(@AuthenticationPrincipal AccountSummary account,
			@Valid @RequestBody InvestorDetails details) {
		return investors.create(account.id(), details);
	}

	@GetMapping("/me")
	InvestorProfile read(@AuthenticationPrincipal AccountSummary account) {
		return investors.findByAccount(account.id());
	}

	@PutMapping("/me")
	InvestorProfile update(@AuthenticationPrincipal AccountSummary account,
			@Valid @RequestBody InvestorDetails details) {
		return investors.update(account.id(), details);
	}
}
