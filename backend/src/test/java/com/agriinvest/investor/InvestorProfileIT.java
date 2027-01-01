package com.agriinvest.investor;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import com.agriinvest.IntegrationTest;
import com.agriinvest.TestBrowser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class InvestorProfileIT {

	private static final String INVESTORS = "/api/v1/investors";
	private static final String MY_PROFILE = "/api/v1/investors/me";

	private int port;
	private TestBrowser investor;

	@BeforeEach
	void signUpAnInvestor(@LocalServerPort int port) {
		this.port = port;
		investor = new TestBrowser(port).signUpAs("INVESTOR");
	}

	@Test
	void createsThenReadsTheProfileOfAnIndividual() {
		var created = body(investor.post(INVESTORS, individual()).expectStatus().isCreated());

		assertThat(created.remove("id")).isNotNull();
		assertThat(created).isEqualTo(individual());
		var read = body(investor.get(MY_PROFILE).expectStatus().isOk());
		read.remove("id");
		assertThat(read).isEqualTo(individual());
	}

	@Test
	void anOrganizationHasNoFirstName() {
		investor.post(INVESTORS, organization()).expectStatus().isCreated().expectBody()
				.jsonPath("$.type").isEqualTo("ORGANIZATION")
				.jsonPath("$.name").isEqualTo("Fonds Exemple")
				.jsonPath("$.firstName").isEmpty();
	}

	@Test
	void anInvestorMayLiveAbroad() {
		var abroad = individual();
		abroad.put("country", "FR");
		abroad.put("phone", "+33612345678");

		investor.post(INVESTORS, abroad).expectStatus().isCreated().expectBody()
				.jsonPath("$.country").isEqualTo("FR");
	}

	@Test
	void updateReplacesTheProfileAndKeepsItsId() {
		var id = body(investor.post(INVESTORS, individual()).expectStatus().isCreated()).get("id");

		investor.put(MY_PROFILE, organization()).expectStatus().isOk();

		investor.get(MY_PROFILE).expectBody()
				.jsonPath("$.id").isEqualTo(id)
				.jsonPath("$.type").isEqualTo("ORGANIZATION")
				.jsonPath("$.firstName").isEmpty();
	}

	/** Un investisseur peut regarder avant de donner ses informations personnelles. */
	@Test
	void theCatalogIsReadableWithoutAProfile() {
		expectRefused(investor.get(MY_PROFILE), 404, "investor-not-found");
		expectRefused(investor.put(MY_PROFILE, individual()), 404, "investor-not-found");

		investor.get("/api/v1/projects").expectStatus().isOk();
	}

	@Test
	void simultaneousCreationsKeepOnlyOneProfile(CapturedOutput output) throws Exception {
		Callable<Integer> creation = () -> investor.post(INVESTORS, individual()).returnResult(String.class)
				.getStatus().value();

		try (var executor = Executors.newFixedThreadPool(4)) {
			var statuses = executor.invokeAll(List.of(creation, creation, creation, creation)).stream()
					.map(future -> future.resultNow()).toList();

			assertThat(statuses).containsExactlyInAnyOrder(201, 409, 409, 409);
		}
		expectRefused(investor.post(INVESTORS, individual()), 409, "investor-already-exists");
		assertThat(output).as("aucune donnée personnelle dans les journaux")
				.doesNotContain("Nom-Prive", "Prenom-Prive", "+237690000000");
	}

	@Test
	void anInvestorNeverReachesTheProfileOfAnother() {
		var id = body(investor.post(INVESTORS, individual()).expectStatus().isCreated()).get("id");
		var other = new TestBrowser(port).signUpAs("INVESTOR");
		expectRefused(other.get(MY_PROFILE), 404, "investor-not-found");

		// L'identifiant d'un autre investisseur glissé dans la requête est ignoré.
		var forged = organization();
		forged.put("id", id);
		assertThat(body(other.post(INVESTORS, forged).expectStatus().isCreated())).doesNotContainEntry("id", id);
		other.put(MY_PROFILE, forged).expectStatus().isOk();

		investor.get(MY_PROFILE).expectBody().jsonPath("$.name").isEqualTo("Nom-Prive");
	}

	@Test
	void onlyInvestorsHaveAccess() {
		for (var browser : List.of(new TestBrowser(port).signUpAs("COMPANY"), new TestBrowser(port).loginAsAdmin())) {
			expectNoAccess(browser, 403, "access-denied");
		}
		expectNoAccess(new TestBrowser(port), 401, "not-authenticated");
	}

	@Test
	void theFirstNameDependsOnTheType() {
		var withoutFirstName = individual();
		withoutFirstName.put("firstName", "  ");
		var withFirstName = organization();
		withFirstName.put("firstName", "Prénom");

		expectRefused(investor.post(INVESTORS, withoutFirstName), 422, "first-name-required");
		expectRefused(investor.post(INVESTORS, withFirstName), 422, "first-name-not-allowed");
		investor.post(INVESTORS, individual()).expectStatus().isCreated();
		expectRefused(investor.put(MY_PROFILE, withoutFirstName), 422, "first-name-required");
	}

	static Stream<Arguments> invalidValues() {
		return Stream.of(
				Arguments.of("type", null),
				Arguments.of("name", "  "),
				Arguments.of("name", "a".repeat(201)),
				Arguments.of("firstName", "a".repeat(201)),
				Arguments.of("phone", null),
				Arguments.of("phone", "690000000"),
				Arguments.of("city", null),
				Arguments.of("city", "a".repeat(101)),
				Arguments.of("country", null),
				Arguments.of("country", "Cameroun"),
				Arguments.of("country", "cm"),
				// Deux lettres, mais aucun pays.
				Arguments.of("country", "XX"));
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void namesTheInvalidField(String field, String value) {
		var profile = individual();
		profile.put(field, value);

		investor.post(INVESTORS, profile).expectStatus().isBadRequest().expectBody()
				.jsonPath("$.code").isEqualTo("validation-failed")
				.jsonPath("$.errors.length()").isEqualTo(1)
				.jsonPath("$.errors[0].field").isEqualTo(field);
		expectRefused(investor.get(MY_PROFILE), 404, "investor-not-found");
	}

	private static void expectNoAccess(TestBrowser browser, int status, String code) {
		expectRefused(browser.post(INVESTORS, individual()), status, code);
		expectRefused(browser.get(MY_PROFILE), status, code);
		expectRefused(browser.put(MY_PROFILE, individual()), status, code);
	}

	private static void expectRefused(RestTestClient.ResponseSpec response, int status, String code) {
		response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> body(RestTestClient.ResponseSpec response) {
		return response.expectBody(Map.class).returnResult().getResponseBody();
	}

	private static Map<String, Object> individual() {
		var profile = new HashMap<String, Object>();
		profile.put("type", "INDIVIDUAL");
		profile.put("name", "Nom-Prive");
		profile.put("firstName", "Prenom-Prive");
		profile.put("phone", "+237690000000");
		profile.put("city", "Douala");
		profile.put("country", "CM");
		return profile;
	}

	private static Map<String, Object> organization() {
		var profile = individual();
		profile.put("type", "ORGANIZATION");
		profile.put("name", "Fonds Exemple");
		profile.remove("firstName");
		return profile;
	}
}
