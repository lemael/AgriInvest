package com.agriinvest.company;

import java.util.UUID;

import com.agriinvest.company.domain.Company;
import com.agriinvest.company.persistence.CompanyRepository;
import com.agriinvest.shared.exception.ConflictException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** L'entreprise est toujours retrouvée par son compte, jamais par un identifiant reçu du client. */
@Service
public class CompanyService {

	private final CompanyRepository companies;

	CompanyService(CompanyRepository companies) {
		this.companies = companies;
	}

	public CompanyProfile create(UUID accountId, CompanyDetails details) {
		if (companies.existsByAccountId(accountId)) {
			throw companyAlreadyExists();
		}
		try {
			return profile(companies.saveAndFlush(new Company(accountId, details)));
		}
		catch (DataIntegrityViolationException exception) {
			if (!companies.existsByAccountId(accountId)) {
				throw exception;
			}
			// Une autre création pour le même compte vient d'aboutir.
			throw companyAlreadyExists();
		}
	}

	@Transactional(readOnly = true)
	public CompanyProfile findByAccount(UUID accountId) {
		return profile(load(accountId));
	}

	@Transactional
	public CompanyProfile update(UUID accountId, CompanyDetails details) {
		var company = load(accountId);
		company.update(details);
		return profile(company);
	}

	private Company load(UUID accountId) {
		return companies.findByAccountId(accountId).orElseThrow(() -> new ResourceNotFoundException(
				"company-not-found", "Vous n'avez pas encore créé le profil de votre entreprise."));
	}

	private static CompanyProfile profile(Company company) {
		return new CompanyProfile(company.getId(), company.getCountry(), company.getDetails());
	}

	private static ConflictException companyAlreadyExists() {
		return new ConflictException("company-already-exists", "Votre compte a déjà un profil d'entreprise.");
	}
}
