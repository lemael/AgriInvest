package com.agriinvest.company.web;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.company.CompanyDetails;
import com.agriinvest.company.CompanyProfile;
import com.agriinvest.company.CompanyService;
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

/** Profil de l'entreprise connectée. */
@RestController
@RequestMapping("/api/v1/companies")
@PreAuthorize("hasRole('COMPANY')")
class CompanyController {

	private final CompanyService companies;

	CompanyController(CompanyService companies) {
		this.companies = companies;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	CompanyProfile create(@AuthenticationPrincipal AccountSummary account, @Valid @RequestBody CompanyDetails details) {
		return companies.create(account.id(), details);
	}

	@GetMapping("/me")
	CompanyProfile read(@AuthenticationPrincipal AccountSummary account) {
		return companies.findByAccount(account.id());
	}

	@PutMapping("/me")
	CompanyProfile update(@AuthenticationPrincipal AccountSummary account, @Valid @RequestBody CompanyDetails details) {
		return companies.update(account.id(), details);
	}
}
