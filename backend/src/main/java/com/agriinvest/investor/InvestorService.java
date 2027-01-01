package com.agriinvest.investor;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.agriinvest.auth.AccountService;
import com.agriinvest.investor.domain.Investor;
import com.agriinvest.investor.persistence.InvestorRepository;
import com.agriinvest.shared.exception.ConflictException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** L'investisseur est toujours retrouvé par son compte, jamais par un identifiant reçu du client. */
@Service
public class InvestorService {

	private final InvestorRepository investors;
	private final AccountService accounts;

	InvestorService(InvestorRepository investors, AccountService accounts) {
		this.investors = investors;
		this.accounts = accounts;
	}

	public InvestorProfile create(UUID accountId, InvestorDetails details) {
		if (investors.existsByAccountId(accountId)) {
			throw investorAlreadyExists();
		}
		try {
			return profile(investors.saveAndFlush(new Investor(accountId, details)));
		}
		catch (DataIntegrityViolationException exception) {
			if (!investors.existsByAccountId(accountId)) {
				throw exception;
			}
			// Une autre création pour le même compte vient d'aboutir.
			throw investorAlreadyExists();
		}
	}

	@Transactional(readOnly = true)
	public InvestorProfile findByAccount(UUID accountId) {
		return profile(load(accountId));
	}

	@Transactional
	public InvestorProfile update(UUID accountId, InvestorDetails details) {
		var investor = load(accountId);
		investor.update(details);
		return profile(investor);
	}

	/** Aucun contrôle d'accès n'est fait ici : ne jamais renvoyer ces données telles quelles à une entreprise. */
	@Transactional(readOnly = true)
	public List<InvestorIdentity> findIdentities(Collection<UUID> investorIds) {
		var found = investors.findAllById(investorIds);
		var emails = accounts.findEmails(found.stream().map(Investor::getAccountId).toList());
		return found.stream().map(investor -> new InvestorIdentity(investor.getId(), investor.getDetails(),
				emails.get(investor.getAccountId()))).toList();
	}

	private Investor load(UUID accountId) {
		return investors.findByAccountId(accountId).orElseThrow(() -> new ResourceNotFoundException(
				"investor-not-found", "Vous n'avez pas encore rempli votre profil d'investisseur."));
	}

	private static InvestorProfile profile(Investor investor) {
		return new InvestorProfile(investor.getId(), investor.getDetails());
	}

	private static ConflictException investorAlreadyExists() {
		return new ConflictException("investor-already-exists", "Votre compte a déjà un profil d'investisseur.");
	}
}
