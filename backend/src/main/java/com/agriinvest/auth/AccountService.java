package com.agriinvest.auth;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.agriinvest.auth.domain.Account;
import com.agriinvest.auth.persistence.AccountRepository;
import com.agriinvest.shared.exception.BusinessRuleException;
import com.agriinvest.shared.exception.ConflictException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AccountService {

	/** Bcrypt ne lit pas les octets suivants. */
	private static final int MAX_PASSWORD_BYTES = 72;

	private final AccountRepository accounts;
	private final PasswordEncoder passwordEncoder;
	private final String unknownAccountHash;

	AccountService(AccountRepository accounts, PasswordEncoder passwordEncoder) {
		this.accounts = accounts;
		this.passwordEncoder = passwordEncoder;
		this.unknownAccountHash = passwordEncoder.encode(UUID.randomUUID().toString());
	}

	/** Crée un compte d'entreprise ou d'investisseur. Un administrateur ne s'inscrit jamais lui-même. */
	public AccountSummary register(String email, String password, AccountRole role) {
		if (role == AccountRole.ADMIN) {
			throw new BusinessRuleException("role-not-allowed", "Ce type de compte ne peut pas être créé par inscription.");
		}
		return create(email, password, role);
	}

	/** Crée l'administrateur s'il n'existe pas. Ne donne jamais ce rôle à un compte déjà inscrit. */
	void ensureAdministrator(String email, String password) {
		var existing = accounts.findByEmail(normalize(email));
		if (existing.isEmpty()) {
			create(email, password, AccountRole.ADMIN);
		}
		else if (existing.get().getRole() != AccountRole.ADMIN) {
			throw new IllegalStateException("ADMIN_EMAIL est déjà utilisé par un compte qui n'est pas administrateur.");
		}
	}

	private AccountSummary create(String email, String password, AccountRole role) {
		if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
			throw new BusinessRuleException("password-too-long", "Le mot de passe est trop long.");
		}
		var normalizedEmail = normalize(email);
		if (accounts.existsByEmail(normalizedEmail)) {
			throw emailAlreadyUsed();
		}
		var account = new Account(normalizedEmail, passwordEncoder.encode(password), role);
		try {
			accounts.saveAndFlush(account);
		}
		catch (DataIntegrityViolationException exception) {
			// Une autre inscription avec la même adresse vient d'aboutir.
			throw emailAlreadyUsed();
		}
		return summarize(account);
	}

	/** Un e-mail inconnu et un mauvais mot de passe donnent la même erreur, après le même temps de calcul. */
	public AccountSummary authenticate(String email, String password) {
		var account = accounts.findByEmail(normalize(email));
		var hash = account.map(Account::getPasswordHash).orElse(unknownAccountHash);
		var passwordMatches = passwordEncoder.matches(password, hash);
		if (account.isEmpty() || !passwordMatches) {
			throw new BadCredentialsException("Identifiants refusés");
		}
		return summarize(account.get());
	}

	/** Adresses e-mail par identifiant de compte. Données personnelles : à montrer seulement si une règle le permet. */
	public Map<UUID, String> findEmails(Collection<UUID> accountIds) {
		return accounts.findAllById(accountIds).stream().collect(Collectors.toMap(Account::getId, Account::getEmail));
	}

	private static String normalize(String email) {
		return email.toLowerCase(Locale.ROOT);
	}

	private static AccountSummary summarize(Account account) {
		return new AccountSummary(account.getId(), account.getEmail(), account.getRole());
	}

	private static ConflictException emailAlreadyUsed() {
		return new ConflictException("email-already-used", "Un compte existe déjà avec cette adresse e-mail.");
	}
}
