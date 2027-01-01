package com.agriinvest.company.web;

import java.util.UUID;

import com.agriinvest.company.CompanyService;
import com.agriinvest.company.VerifiedCompany;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Profil d'une entreprise vérifiée, vu par un investisseur. */
@RestController
@PreAuthorize("hasRole('INVESTOR')")
class VerifiedCompanyController {

	private final CompanyService companies;

	VerifiedCompanyController(CompanyService companies) {
		this.companies = companies;
	}

	@GetMapping("/api/v1/companies/{id}")
	VerifiedCompany read(@PathVariable UUID id) {
		return companies.findVerified(id);
	}
}
