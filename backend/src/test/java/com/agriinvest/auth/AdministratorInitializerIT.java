package com.agriinvest.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.util.UUID;

import com.agriinvest.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class AdministratorInitializerIT {

	private static final String PASSWORD = "un-mot-de-passe-solide";

	@Autowired
	AccountService accounts;

	@Autowired
	JdbcTemplate jdbc;

	private final String email = UUID.randomUUID() + "@example.com";

	@Test
	void createsTheAdministratorOnceAndKeepsItsPassword() {
		initialize(email, PASSWORD);
		initialize(email.toUpperCase(), "un-autre-mot-de-passe");

		assertThat(accounts.authenticate(email, PASSWORD).role()).isEqualTo(AccountRole.ADMIN);
	}

	@Test
	void doesNothingWithoutConfiguration() {
		var before = countAccounts();

		initialize("", "");

		assertThat(countAccounts()).isEqualTo(before);
	}

	@Test
	void neverPromotesAnExistingAccount() {
		accounts.register(email, PASSWORD, AccountRole.INVESTOR);

		assertThatIllegalStateException().isThrownBy(() -> initialize(email, PASSWORD))
				.withMessageNotContaining(email);

		assertThat(accounts.authenticate(email, PASSWORD).role()).isEqualTo(AccountRole.INVESTOR);
	}

	@ParameterizedTest
	@CsvSource({"admin2@example.com,''", "'',un-mot-de-passe-solide", "admin2@example.com,trop-court"})
	void refusesAnIncompleteOrWeakConfiguration(String email, String password) {
		var before = countAccounts();

		assertThatIllegalStateException().isThrownBy(() -> initialize(email, password));

		assertThat(countAccounts()).isEqualTo(before);
	}

	private void initialize(String email, String password) {
		new AdministratorInitializer(accounts, email, password).run(null);
	}

	private int countAccounts() {
		return jdbc.queryForObject("select count(*) from account", Integer.class);
	}
}
