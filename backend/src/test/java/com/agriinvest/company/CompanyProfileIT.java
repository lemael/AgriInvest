package com.agriinvest.company;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class CompanyProfileIT {

	private static final String COMPANIES = "/api/v1/companies";
	private static final String MY_COMPANY = "/api/v1/companies/me";

	private int port;
	private TestBrowser company;

	@BeforeEach
	void signUpACompany(@LocalServerPort int port) {
		this.port = port;
		company = new TestBrowser(port).signUpAs("COMPANY");
	}

	@Test
	void createsThenReadsACompleteProfile() {
		expectCompleteProfile(company.post(COMPANIES, completeProfile()).expectStatus().isCreated());
		expectCompleteProfile(company.get(MY_COMPANY).expectStatus().isOk());
	}

	@Test
	void onlyTheEssentialInformationIsRequired() {
		company.post(COMPANIES, minimalProfile("Ferme Minimale")).expectStatus().isCreated().expectBody()
				.jsonPath("$.name").isEqualTo("Ferme Minimale")
				.jsonPath("$.taxNumber").isEmpty();
	}

	@Test
	void updateReplacesTheProfileAndKeepsItsId() {
		var id = profileId(company.post(COMPANIES, completeProfile()));

		company.put(MY_COMPANY, minimalProfile("Nouveau nom")).expectStatus().isOk();

		company.get(MY_COMPANY).expectStatus().isOk().expectBody()
				.jsonPath("$.id").isEqualTo(id)
				.jsonPath("$.name").isEqualTo("Nouveau nom")
				.jsonPath("$.taxNumber").isEmpty();
	}

	@Test
	void trimsTextAndTreatsBlankTextAsMissing() {
		var profile = minimalProfile("  Ferme du Mbam  ");
		profile.put("website", "   ");

		company.post(COMPANIES, profile).expectStatus().isCreated().expectBody()
				.jsonPath("$.name").isEqualTo("Ferme du Mbam")
				.jsonPath("$.website").isEmpty();
	}

	@Test
	void profileMustExistBeforeBeingReadOrUpdated() {
		company.get(MY_COMPANY).expectStatus().isNotFound().expectBody()
				.jsonPath("$.code").isEqualTo("company-not-found");
		company.put(MY_COMPANY, minimalProfile("Ferme")).expectStatus().isNotFound().expectBody()
				.jsonPath("$.code").isEqualTo("company-not-found");
	}

	@Test
	void anAccountHasOnlyOneCompany() {
		company.post(COMPANIES, minimalProfile("Première")).expectStatus().isCreated();

		company.post(COMPANIES, minimalProfile("Deuxième")).expectStatus().isEqualTo(409).expectBody()
				.jsonPath("$.code").isEqualTo("company-already-exists");

		company.get(MY_COMPANY).expectBody().jsonPath("$.name").isEqualTo("Première");
	}

	@Test
	void simultaneousCreationsKeepOnlyOneCompany(CapturedOutput output) throws Exception {
		Callable<Integer> creation = () -> company.post(COMPANIES, completeProfile()).returnResult(String.class)
				.getStatus().value();

		try (var executor = Executors.newFixedThreadPool(4)) {
			var statuses = executor.invokeAll(List.of(creation, creation, creation, creation)).stream()
					.map(future -> future.resultNow()).toList();

			assertThat(statuses).containsExactlyInAnyOrder(201, 409, 409, 409);
		}
		assertThat(output).as("aucune donnée privée dans les journaux")
				.doesNotContain("M012345678901X", "+237690000000");
	}

	@Test
	void aCompanyNeverReachesTheProfileOfAnother() {
		var id = profileId(company.post(COMPANIES, minimalProfile("Ferme A")));
		var other = new TestBrowser(port).signUpAs("COMPANY");
		other.get(MY_COMPANY).expectStatus().isNotFound();

		// L'identifiant d'une autre entreprise glissé dans la requête est ignoré.
		var forged = minimalProfile("Ferme B");
		forged.put("id", id);
		assertThat(profileId(other.post(COMPANIES, forged))).isNotEqualTo(id);
		other.put(MY_COMPANY, forged).expectStatus().isOk();

		company.get(MY_COMPANY).expectBody().jsonPath("$.name").isEqualTo("Ferme A");
	}

	@Test
	void anInvestorHasNoAccess() {
		var investor = new TestBrowser(port).signUpAs("INVESTOR");

		expectRefused(investor.post(COMPANIES, completeProfile()), 403, "access-denied");
		expectRefused(investor.get(MY_COMPANY), 403, "access-denied");
		expectRefused(investor.put(MY_COMPANY, completeProfile()), 403, "access-denied");
	}

	@Test
	void anAnonymousVisitorHasNoAccess() {
		var visitor = new TestBrowser(port);

		expectRefused(visitor.post(COMPANIES, completeProfile()), 401, "not-authenticated");
		expectRefused(visitor.get(MY_COMPANY), 401, "not-authenticated");
		expectRefused(visitor.put(MY_COMPANY, completeProfile()), 401, "not-authenticated");
	}

	static Stream<Arguments> invalidValues() {
		return Stream.of(
				Arguments.of("name", null),
				Arguments.of("name", "   "),
				Arguments.of("name", "a".repeat(201)),
				Arguments.of("legalForm", null),
				Arguments.of("sector", null),
				Arguments.of("city", null),
				Arguments.of("region", null),
				Arguments.of("foundedOn", LocalDate.now().plusDays(2).toString()),
				Arguments.of("phone", "690000000"),
				Arguments.of("email", "pas-un-email"),
				// Ce lien sera cliquable dans l'application : seules les adresses web sont acceptées.
				Arguments.of("website", "javascript:alert(1)"),
				Arguments.of("employeeCount", -1),
				Arguments.of("totalAreaHa", 0),
				Arguments.of("totalAreaHa", 1.234));
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void namesTheInvalidField(String field, Object value) {
		var profile = completeProfile();
		profile.put(field, value);

		company.post(COMPANIES, profile).expectStatus().isBadRequest().expectBody()
				.jsonPath("$.code").isEqualTo("validation-failed")
				.jsonPath("$.errors.length()").isEqualTo(1)
				.jsonPath("$.errors[0].field").isEqualTo(field);
		company.get(MY_COMPANY).expectStatus().isNotFound();
	}

	@Test
	void updateIsValidatedToo() {
		company.post(COMPANIES, minimalProfile("Ferme")).expectStatus().isCreated();

		company.put(MY_COMPANY, minimalProfile(null)).expectStatus().isBadRequest();
	}

	@ParameterizedTest
	@ValueSource(strings = {"legalForm", "sector", "region"})
	void refusesAnUnknownListValue(String field) {
		var profile = completeProfile();
		profile.put(field, "INCONNU");

		company.post(COMPANIES, profile).expectStatus().isBadRequest();
	}

	private static void expectCompleteProfile(RestTestClient.ResponseSpec response) {
		var body = response.expectBody()
				.jsonPath("$.id").isNotEmpty()
				.jsonPath("$.country").isEqualTo("CM")
				.jsonPath("$.verificationStatus").isEqualTo("PENDING")
				.jsonPath("$.rejectionReason").isEmpty()
				.jsonPath("$.length()").isEqualTo(completeProfile().size() + 4);
		completeProfile().forEach((field, value) -> body.jsonPath("$." + field).isEqualTo(value));
	}

	private static void expectRefused(RestTestClient.ResponseSpec response, int status, String code) {
		response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
	}

	private static String profileId(RestTestClient.ResponseSpec response) {
		return (String) response.expectStatus().isCreated().expectBody(Map.class).returnResult()
				.getResponseBody().get("id");
	}

	private static Map<String, Object> minimalProfile(String name) {
		var profile = new HashMap<String, Object>();
		profile.put("name", name);
		profile.put("legalForm", "SOLE_PROPRIETORSHIP");
		profile.put("sector", "LIVESTOCK");
		profile.put("city", "Bafoussam");
		profile.put("region", "WEST");
		return profile;
	}

	private static Map<String, Object> completeProfile() {
		var profile = minimalProfile("AgroPlus SARL");
		profile.put("legalForm", "SARL");
		profile.put("subSector", "Élevage de poulets");
		profile.put("foundedOn", "2022-03-15");
		profile.put("registrationNumber", "RC/BFM/2022/B/123");
		profile.put("taxNumber", "M012345678901X");
		profile.put("phone", "+237690000000");
		profile.put("email", "contact@example.com");
		profile.put("website", "https://www.example.com");
		profile.put("managerName", "Responsable Exemple");
		profile.put("employeeCount", 15);
		profile.put("totalAreaHa", 20.5);
		return profile;
	}
}
