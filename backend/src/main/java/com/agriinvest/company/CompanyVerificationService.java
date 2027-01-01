package com.agriinvest.company;

import java.util.UUID;

import com.agriinvest.company.domain.Company;
import com.agriinvest.company.persistence.CompanyRepository;
import com.agriinvest.shared.exception.ConflictException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Vérification des entreprises par un administrateur, avant qu'un investisseur puisse les voir. */
@Service
public class CompanyVerificationService {

	/** Les dossiers les plus anciens d'abord. L'identifiant rend l'ordre stable d'une page à l'autre. */
	private static final Sort OLDEST_FIRST = Sort.by("updatedAt", "id");

	private final CompanyRepository companies;

	CompanyVerificationService(CompanyRepository companies) {
		this.companies = companies;
	}

	@Transactional(readOnly = true)
	public PageResponse<CompanyReview> list(VerificationStatus status, int page, int size) {
		return PageResponse.of(companies.findByVerificationStatus(status, PageRequest.of(page, size, OLDEST_FIRST)),
				CompanyVerificationService::review);
	}

	@Transactional(readOnly = true)
	public CompanyReview find(UUID companyId) {
		return review(load(companyId));
	}

	/** {@code version} est celle du dossier que l'administrateur a lu. */
	@Transactional
	public CompanyReview approve(UUID companyId, long version, UUID administratorId) {
		var company = loadForDecision(companyId, version, VerificationStatus.VERIFIED);
		company.approve(administratorId);
		return review(companies.saveAndFlush(company));
	}

	/** Refuse une entreprise, ou retire une entreprise déjà vérifiée. */
	@Transactional
	public CompanyReview reject(UUID companyId, long version, String reason, UUID administratorId) {
		var company = loadForDecision(companyId, version, VerificationStatus.REJECTED);
		company.reject(reason, administratorId);
		return review(companies.saveAndFlush(company));
	}

	private Company loadForDecision(UUID companyId, long version, VerificationStatus decision) {
		var company = load(companyId);
		if (company.getVersion() != version) {
			throw new ConflictException("company-changed",
					"Ce dossier a changé depuis que vous l'avez ouvert. Relisez-le avant de décider.");
		}
		if (company.getVerificationStatus() == decision) {
			throw new ConflictException("decision-already-taken", "Cette décision a déjà été prise.");
		}
		return company;
	}

	private Company load(UUID companyId) {
		return companies.findById(companyId).orElseThrow(
				() -> new ResourceNotFoundException("company-not-found", "Cette entreprise n'existe pas."));
	}

	private static CompanyReview review(Company company) {
		return new CompanyReview(company.getId(), company.getVersion(), company.getVerificationStatus(),
				company.getRejectionReason(), company.getUpdatedAt(), company.getCountry(), company.getDetails());
	}
}
