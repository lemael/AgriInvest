package com.agriinvest.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.agriinvest.auth.domain.Account;
import com.agriinvest.auth.persistence.AccountRepository;
import com.agriinvest.shared.exception.BusinessRuleException;
import com.agriinvest.shared.exception.ConflictException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AccountService {

	/** Bcrypt ne lit pas les octets suivants. */
	private static final int MAX_PASSWORD_BYTES = 72;

	private final AccountRepository accounts;
	private final PasswordEncoder passwordEncoder;

	AccountService(AccountRepository accounts, PasswordEncoder passwordEncoder) {
		this.accounts = accounts;
		this.passwordEncoder = passwordEncoder;
	}

	/** Crée un compte d'entreprise ou d'investisseur. Un administrateur ne s'inscrit jamais lui-même. */
	public AccountSummary register(String email, String password, AccountRole role) {
		if (role == AccountRole.ADMIN) {
			throw new BusinessRuleException("role-not-allowed", "Ce type de compte ne peut pas être créé par inscription.");
		}
		if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
			throw new BusinessRuleException("password-too-long", "Le mot de passe est trop long.");
		}
		var normalizedEmail = email.toLowerCase(Locale.ROOT);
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
		return new AccountSummary(account.getId(), account.getEmail(), account.getRole());
	}

	private static ConflictException emailAlreadyUsed() {
		return new ConflictException("email-already-used", "Un compte existe déjà avec cette adresse e-mail.");
	}
}
