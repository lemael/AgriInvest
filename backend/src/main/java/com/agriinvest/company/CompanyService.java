package com.agriinvest.company;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.agriinvest.company.domain.Company;
import com.agriinvest.company.persistence.CompanyRepository;
import com.agriinvest.shared.exception.ConflictException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Une entreprise qui gère son profil est retrouvée par son compte, jamais par un identifiant reçu du client. */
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

	/** Une entreprise non vérifiée donne la même erreur qu'une entreprise qui n'existe pas. */
	@Transactional(readOnly = true)
	public VerifiedCompany findVerified(UUID companyId) {
		return companies.findByIdAndVerificationStatus(companyId, VerificationStatus.VERIFIED)
				.map(CompanyService::verifiedCompany)
				.orElseThrow(() -> new ResourceNotFoundException("company-not-found", "Cette entreprise n'existe pas."));
	}

	/** Entreprises vérifiées d'un secteur et d'une région. Un critère {@code null} ne limite rien. */
	@Transactional(readOnly = true)
	public List<UUID> findVerifiedIds(Sector sector, Region region) {
		return companies.findVerifiedIds(sector, region);
	}

	/** Les entreprises inconnues ou non vérifiées sont absentes du résultat. */
	@Transactional(readOnly = true)
	public List<VerifiedCompany> findVerified(Collection<UUID> companyIds) {
		return companies.findByIdInAndVerificationStatus(companyIds, VerificationStatus.VERIFIED).stream()
				.map(CompanyService::verifiedCompany).toList();
	}

	/** Aucun contrôle d'accès n'est fait ici : à n'utiliser que pour des entreprises déjà liées au compte. */
	@Transactional(readOnly = true)
	public List<CompanyReference> findReferences(Collection<UUID> companyIds) {
		return companies.findAllById(companyIds).stream().map(company -> new CompanyReference(company.getId(),
				company.getDetails().name(), company.getVerificationStatus() == VerificationStatus.VERIFIED)).toList();
	}

	private Company load(UUID accountId) {
		return companies.findByAccountId(accountId).orElseThrow(() -> new ResourceNotFoundException(
				"company-not-found", "Vous n'avez pas encore créé le profil de votre entreprise."));
	}

	private static CompanyProfile profile(Company company) {
		return new CompanyProfile(company.getId(), company.getCountry(), company.getVerificationStatus(),
				company.getRejectionReason(), company.getDetails());
	}

	private static VerifiedCompany verifiedCompany(Company company) {
		var details = company.getDetails();
		return new VerifiedCompany(company.getId(), details.name(), details.sector(), details.city(), details.region(),
				details.foundedOn(), details.employeeCount(), details.totalAreaHa(), details.website());
	}

	private static ConflictException companyAlreadyExists() {
		return new ConflictException("company-already-exists", "Votre compte a déjà un profil d'entreprise.");
	}
}
