package com.agriinvest.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Crée le premier compte administrateur au démarrage, à partir de {@code ADMIN_EMAIL} et
 * {@code ADMIN_PASSWORD}. Un compte qui existe déjà n'est jamais modifié.
 */
@Component
class AdministratorInitializer implements ApplicationRunner {

	private static final int MIN_PASSWORD_LENGTH = 12;

	private final AccountService accounts;
	private final String email;
	private final String password;

	AdministratorInitializer(AccountService accounts, @Value("${agriinvest.administrator.email}") String email,
			@Value("${agriinvest.administrator.password}") String password) {
		this.accounts = accounts;
		this.email = email;
		this.password = password;
	}

	@Override
	public void run(ApplicationArguments arguments) {
		if (email.isBlank() && password.isBlank()) {
			return;
		}
		if (email.isBlank() || password.length() < MIN_PASSWORD_LENGTH) {
			throw new IllegalStateException(
					"ADMIN_EMAIL et ADMIN_PASSWORD doivent être remplis ensemble, avec un mot de passe d'au moins 12 caractères.");
		}
		accounts.ensureAdministrator(email.strip(), password);
	}
}
