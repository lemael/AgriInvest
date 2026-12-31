package com.agriinvest.auth;

import static com.agriinvest.TestBrowser.CSRF_COOKIE;
import static com.agriinvest.TestBrowser.SESSION_COOKIE;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;

import com.agriinvest.IntegrationTest;
import com.agriinvest.TestBrowser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class LoginIT {

	private static final String PASSWORD = "un-mot-de-passe-solide";

	private final String email = UUID.randomUUID() + "@example.com";
	private TestBrowser browser;

	@BeforeEach
	void registerAnInvestor(@LocalServerPort int port) {
		browser = new TestBrowser(port);
		browser.post("/api/v1/auth/register", Map.of("email", email, "password", PASSWORD, "role", "INVESTOR"))
				.expectStatus().isCreated();
	}

	@Test
	void loginOpensASession() {
		login(email, PASSWORD).expectStatus().isOk().expectBody()
				.jsonPath("$.id").isNotEmpty()
				.jsonPath("$.email").isEqualTo(email)
				.jsonPath("$.role").isEqualTo("INVESTOR")
				.jsonPath("$.length()").isEqualTo(3);

		me().expectStatus().isOk().expectBody().jsonPath("$.email").isEqualTo(email);
	}

	@Test
	void emailCaseDoesNotMatter() {
		login(email.toUpperCase(), PASSWORD).expectStatus().isOk();
	}

	@Test
	void wrongPasswordAndUnknownEmailGiveTheSameAnswer() {
		var wrongPassword = refusedLogin(email, "un-autre-mot-de-passe");
		var unknownEmail = refusedLogin("inconnu-" + email, PASSWORD);

		assertThat(wrongPassword).isEqualTo(unknownEmail).contains("\"code\":\"invalid-credentials\"");
		me().expectStatus().isUnauthorized();
	}

	@Test
	void anonymousVisitorIsRefusedWithoutOpeningASession() {
		me().expectStatus().isUnauthorized()
				.expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody().jsonPath("$.code").isEqualTo("not-authenticated");

		assertThat(browser.cookie(SESSION_COOKIE)).isNull();
	}

	@Test
	void loginRenewsTheSessionAndTheCsrfToken() {
		login(email, PASSWORD).expectStatus().isOk();
		var firstSession = browser.cookie(SESSION_COOKIE);
		var firstToken = browser.cookie(CSRF_COOKIE);

		login(email, PASSWORD).expectStatus().isOk();

		assertThat(browser.cookie(SESSION_COOKIE)).isNotNull().isNotEqualTo(firstSession);
		assertThat(browser.cookie(CSRF_COOKIE)).isNotNull().isNotEqualTo(firstToken);
	}

	@Test
	void logoutEndsTheSessionOnTheServer() {
		login(email, PASSWORD).expectStatus().isOk();
		var session = browser.cookie(SESSION_COOKIE);

		browser.post("/api/v1/auth/logout").expectStatus().isNoContent();

		assertThat(browser.cookie(SESSION_COOKIE)).isNull();
		browser.setCookie(SESSION_COOKIE, session);
		me().expectStatus().isUnauthorized();
	}

	@Test
	void requestWithoutCsrfTokenIsRefused() {
		browser.removeCookie(CSRF_COOKIE);

		login(email, PASSWORD).expectStatus().isForbidden()
				.expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody().jsonPath("$.code").isEqualTo("invalid-csrf-token");
	}

	@Test
	void cookiesAreProtected() {
		login(email, PASSWORD).expectStatus().isOk();

		assertThat(browser.setCookieHeader(SESSION_COOKIE)).contains("HttpOnly", "Secure", "SameSite=Lax");
		// Le frontend doit pouvoir lire ce cookie pour renvoyer le jeton.
		assertThat(browser.setCookieHeader(CSRF_COOKIE)).contains("Secure", "SameSite=Lax").doesNotContain("HttpOnly");
	}

	private RestTestClient.ResponseSpec login(String email, String password) {
		return browser.post("/api/v1/auth/login", Map.of("email", email, "password", password));
	}

	private String refusedLogin(String email, String password) {
		return login(email, password).expectStatus().isUnauthorized()
				.expectBody(String.class).returnResult().getResponseBody();
	}

	private RestTestClient.ResponseSpec me() {
		return browser.get("/api/v1/auth/me");
	}
}
