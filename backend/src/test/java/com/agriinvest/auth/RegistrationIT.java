package com.agriinvest.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import com.agriinvest.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class RegistrationIT {

	private static final String PASSWORD = "un-mot-de-passe-solide";

	@Autowired
	JdbcTemplate jdbc;

	private RestTestClient client;

	@BeforeEach
	void createClient(@LocalServerPort int port) {
		client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
	}

	@ParameterizedTest
	@ValueSource(strings = {"COMPANY", "INVESTOR"})
	void createsAnAccount(String role) {
		var email = uniqueEmail();

		register(email, PASSWORD, role).expectStatus().isCreated().expectBody()
				.jsonPath("$.id").isNotEmpty()
				.jsonPath("$.email").isEqualTo(email)
				.jsonPath("$.role").isEqualTo(role)
				.jsonPath("$.length()").isEqualTo(3);

		assertThat(countAccounts(email)).isEqualTo(1);
	}

	@Test
	void storesOnlyAHashOfThePassword() {
		var email = uniqueEmail();

		register(email, PASSWORD, "INVESTOR").expectStatus().isCreated();

		var hash = jdbc.queryForObject("select password_hash from account where email = ?", String.class, email);
		assertThat(hash).startsWith("{bcrypt}").doesNotContain(PASSWORD);
		assertThat(PasswordEncoderFactories.createDelegatingPasswordEncoder().matches(PASSWORD, hash)).isTrue();
	}

	@Test
	void refusesAnEmailAlreadyUsedWhateverItsCase() {
		var email = uniqueEmail();
		register(email.toUpperCase(), PASSWORD, "COMPANY").expectStatus().isCreated();

		register(email, PASSWORD, "INVESTOR").expectStatus().isEqualTo(409).expectBody()
				.jsonPath("$.code").isEqualTo("email-already-used");

		assertThat(countAccounts(email)).isEqualTo(1);
	}

	@Test
	void simultaneousRegistrationsCreateOnlyOneAccount(CapturedOutput output) throws Exception {
		var email = uniqueEmail();
		Callable<Integer> registration = () -> register(email, PASSWORD, "COMPANY").returnResult(String.class)
				.getStatus().value();

		try (var executor = Executors.newFixedThreadPool(4)) {
			var statuses = executor.invokeAll(List.of(registration, registration, registration, registration)).stream()
					.map(future -> future.resultNow()).toList();

			assertThat(statuses).containsExactlyInAnyOrder(201, 409, 409, 409);
		}
		assertThat(countAccounts(email)).isEqualTo(1);
		assertThat(output).as("aucune donnée personnelle dans les journaux").doesNotContain(email);
	}

	@Test
	void nobodyCanRegisterAsAdministrator() {
		var email = uniqueEmail();

		register(email, PASSWORD, "ADMIN").expectStatus().isEqualTo(422).expectBody()
				.jsonPath("$.code").isEqualTo("role-not-allowed");

		assertThat(countAccounts(email)).isZero();
	}

	static Stream<Arguments> invalidRequests() {
		return Stream.of(
				Arguments.of("email", "pas-un-email", PASSWORD, "COMPANY"),
				Arguments.of("email", null, PASSWORD, "COMPANY"),
				Arguments.of("password", "a@example.com", "trop-court", "COMPANY"),
				Arguments.of("password", "a@example.com", null, "COMPANY"),
				Arguments.of("role", "a@example.com", PASSWORD, null));
	}

	@ParameterizedTest
	@MethodSource("invalidRequests")
	void namesTheInvalidFieldWithoutRepeatingItsValue(String field, String email, String password, String role) {
		var body = register(email, password, role).expectStatus().isBadRequest()
				.expectBody(String.class).returnResult().getResponseBody();

		assertThat(body).contains("\"code\":\"validation-failed\"", "\"field\":\"" + field + "\"")
				.doesNotContain("trop-court", PASSWORD);
	}

	@Test
	void refusesAPasswordLongerThanBcryptCanHandle() {
		// 40 caractères accentués occupent 80 octets, au-delà des 72 octets lus par bcrypt.
		register(uniqueEmail(), "é".repeat(40), "COMPANY").expectStatus().isEqualTo(422).expectBody()
				.jsonPath("$.code").isEqualTo("password-too-long");
	}

	private RestTestClient.ResponseSpec register(String email, String password, String role) {
		var body = new HashMap<String, String>();
		body.put("email", email);
		body.put("password", password);
		body.put("role", role);
		return client.post().uri("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).body(body).exchange();
	}

	private int countAccounts(String email) {
		return jdbc.queryForObject("select count(*) from account where email = ?", Integer.class, email);
	}

	private static String uniqueEmail() {
		return UUID.randomUUID() + "@example.com";
	}
}
