package com.agriinvest.project;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import com.agriinvest.IntegrationTest;
import com.agriinvest.TestBrowser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class ProjectIT {

	private static final String PROJECTS = "/api/v1/companies/me/projects";

	private int port;
	private TestBrowser company;
	private String companyId;

	@BeforeEach
	void createACompany(@LocalServerPort int port) {
		this.port = port;
		company = new TestBrowser(port).signUpAs("COMPANY");
		companyId = createProfile(company);
	}

	@Test
	void createsADraftBeforeTheVerificationOfTheCompany() {
		var id = id(company.post(PROJECTS, project("  Nouveau poulailler  ")));

		company.get(PROJECTS + "/" + id).expectStatus().isOk().expectBody()
				.jsonPath("$.id").isEqualTo(id)
				.jsonPath("$.title").isEqualTo("Nouveau poulailler")
				.jsonPath("$.description").isEqualTo("Construire un bâtiment.\nAcheter 2 000 poussins.")
				.jsonPath("$.status").isEqualTo("DRAFT")
				.jsonPath("$.publishedAt").isEmpty()
				.jsonPath("$.withdrawnAt").isEmpty();
	}

	@Test
	void aDraftCanBeChanged() {
		var id = createProject("Ancien titre");

		company.put(PROJECTS + "/" + id, project("Nouveau titre")).expectStatus().isOk();

		company.get(PROJECTS + "/" + id).expectBody().jsonPath("$.title").isEqualTo("Nouveau titre");
	}

	@Test
	void onlyAVerifiedCompanyPublishes() {
		var id = createProject("Projet");

		expectRefused(company.post(PROJECTS + "/" + id + "/publish"), 422, "company-not-verified");
		decide("reject");
		expectRefused(company.post(PROJECTS + "/" + id + "/publish"), 422, "company-not-verified");
		expectStatus(id, "DRAFT");

		decide("approve");
		company.post(PROJECTS + "/" + id + "/publish").expectStatus().isOk().expectBody()
				.jsonPath("$.status").isEqualTo("PUBLISHED")
				.jsonPath("$.publishedAt").isNotEmpty();
		expectStatus(id, "PUBLISHED");
	}

	@Test
	void aPublishedProjectIsFrozen() {
		var id = createPublishedProject();

		expectRefused(company.put(PROJECTS + "/" + id, project("Autre titre")), 409, "project-not-draft");
		expectRefused(company.post(PROJECTS + "/" + id + "/publish"), 409, "project-not-draft");

		company.get(PROJECTS + "/" + id).expectBody().jsonPath("$.title").isEqualTo("Projet");
	}

	@Test
	void aWithdrawnProjectStaysVisibleButNeverComesBack() {
		var id = createPublishedProject();

		company.post(PROJECTS + "/" + id + "/withdraw").expectStatus().isOk().expectBody()
				.jsonPath("$.status").isEqualTo("WITHDRAWN")
				.jsonPath("$.publishedAt").isNotEmpty()
				.jsonPath("$.withdrawnAt").isNotEmpty();

		expectRefused(company.post(PROJECTS + "/" + id + "/withdraw"), 409, "project-not-published");
		expectRefused(company.post(PROJECTS + "/" + id + "/publish"), 409, "project-not-draft");
		expectRefused(company.put(PROJECTS + "/" + id, project("Autre titre")), 409, "project-not-draft");
		expectStatus(id, "WITHDRAWN");
	}

	@Test
	void aDraftCannotBeWithdrawn() {
		expectRefused(company.post(PROJECTS + "/" + createProject("Projet") + "/withdraw"), 409,
				"project-not-published");
	}

	/** Le retrait doit rester possible même si l'entreprise a perdu sa vérification. */
	@Test
	void anUnverifiedCompanyCanStillWithdraw() {
		var id = createPublishedProject();
		decide("reject");

		company.post(PROJECTS + "/" + id + "/withdraw").expectStatus().isOk();
	}

	@Test
	void listsOnlyItsOwnProjectsFromTheMostRecent() {
		for (var title : List.of("Premier", "Deuxième", "Troisième")) {
			createProject(title);
		}
		var other = new TestBrowser(port).signUpAs("COMPANY");
		createProfile(other);
		id(other.post(PROJECTS, project("Projet d'une autre entreprise")));

		company.get(PROJECTS + "?size=2").expectStatus().isOk().expectBody()
				.jsonPath("$.items[*].title").isEqualTo(List.of("Troisième", "Deuxième"))
				.jsonPath("$.totalItems").isEqualTo(3);
		company.get(PROJECTS + "?size=101").expectStatus().isBadRequest();
	}

	@Test
	void aCompanyProfileIsNeededFirst() {
		var withoutProfile = new TestBrowser(port).signUpAs("COMPANY");

		expectRefused(withoutProfile.post(PROJECTS, project("Projet")), 404, "company-not-found");
		expectRefused(withoutProfile.get(PROJECTS), 404, "company-not-found");
	}

	@Test
	void theProjectOfAnotherCompanyLooksLikeAnUnknownOne() {
		var id = createPublishedProject();
		var other = new TestBrowser(port).signUpAs("COMPANY");
		createProfile(other);

		for (var project : List.of(id, UUID.randomUUID().toString())) {
			expectRefused(other.get(PROJECTS + "/" + project), 404, "project-not-found");
			expectRefused(other.put(PROJECTS + "/" + project, project("Volé")), 404, "project-not-found");
			expectRefused(other.post(PROJECTS + "/" + project + "/publish"), 404, "project-not-found");
			expectRefused(other.post(PROJECTS + "/" + project + "/withdraw"), 404, "project-not-found");
		}
		expectStatus(id, "PUBLISHED");
	}

	@Test
	void onlyCompaniesHaveAccess() {
		var id = createProject("Projet");

		for (var browser : List.of(new TestBrowser(port).signUpAs("INVESTOR"), new TestBrowser(port).loginAsAdmin())) {
			expectNoAccess(browser, id, 403, "access-denied");
		}
		expectNoAccess(new TestBrowser(port), id, 401, "not-authenticated");
	}

	static Stream<Arguments> invalidValues() {
		return Stream.of(
				Arguments.of("title", null),
				Arguments.of("title", "   "),
				Arguments.of("title", "a".repeat(151)),
				Arguments.of("description", null),
				Arguments.of("description", "   "),
				Arguments.of("description", "a".repeat(5001)));
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void namesTheInvalidField(String field, String value) {
		var id = createProject("Projet");
		var project = project("Projet");
		project.put(field, value);

		for (var response : List.of(company.post(PROJECTS, project), company.put(PROJECTS + "/" + id, project))) {
			response.expectStatus().isBadRequest().expectBody()
					.jsonPath("$.code").isEqualTo("validation-failed")
					.jsonPath("$.errors.length()").isEqualTo(1)
					.jsonPath("$.errors[0].field").isEqualTo(field);
		}
	}

	private String createProject(String title) {
		var id = id(company.post(PROJECTS, project(title)));
		company.put(PROJECTS + "/" + id + "/funding-need", FundingNeedIT.need()).expectStatus().isOk();
		return id;
	}

	private String createPublishedProject() {
		decide("approve");
		var id = createProject("Projet");
		company.post(PROJECTS + "/" + id + "/publish").expectStatus().isOk();
		return id;
	}

	private void decide(String decision) {
		var admin = new TestBrowser(port).loginAsAdmin();
		var review = "/api/v1/admin/companies/" + companyId;
		var version = admin.get(review).expectStatus().isOk().expectBody(Map.class).returnResult().getResponseBody()
				.get("version");
		admin.post(review + "/" + decision, Map.of("version", version, "reason", "Motif")).expectStatus().isOk();
	}

	private void expectStatus(String id, String status) {
		company.get(PROJECTS + "/" + id).expectStatus().isOk().expectBody().jsonPath("$.status").isEqualTo(status);
	}

	private static void expectNoAccess(TestBrowser browser, String id, int status, String code) {
		expectRefused(browser.get(PROJECTS), status, code);
		expectRefused(browser.post(PROJECTS, project("Projet")), status, code);
		expectRefused(browser.get(PROJECTS + "/" + id), status, code);
		expectRefused(browser.put(PROJECTS + "/" + id, project("Projet")), status, code);
		expectRefused(browser.post(PROJECTS + "/" + id + "/publish"), status, code);
		expectRefused(browser.post(PROJECTS + "/" + id + "/withdraw"), status, code);
	}

	private static void expectRefused(RestTestClient.ResponseSpec response, int status, String code) {
		response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
	}

	private static String createProfile(TestBrowser browser) {
		return id(browser.post("/api/v1/companies", Map.of("name", "AgroPlus", "legalForm", "GIC", "sector",
				"LIVESTOCK", "city", "Bafia", "region", "Centre")));
	}

	private static String id(RestTestClient.ResponseSpec response) {
		return (String) response.expectStatus().isCreated().expectBody(Map.class).returnResult()
				.getResponseBody().get("id");
	}

	private static Map<String, Object> project(String title) {
		var project = new HashMap<String, Object>();
		project.put("title", title);
		project.put("description", "Construire un bâtiment.\nAcheter 2 000 poussins.");
		return project;
	}
}
