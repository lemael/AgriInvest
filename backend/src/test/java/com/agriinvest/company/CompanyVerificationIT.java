package com.agriinvest.company;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.agriinvest.IntegrationTest;
import com.agriinvest.TestBrowser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class CompanyVerificationIT {

	private static final String MY_COMPANY = "/api/v1/companies/me";
	private static final String REVIEWS = "/api/v1/admin/companies";

	@Autowired
	JdbcTemplate jdbc;

	private int port;
	private TestBrowser company;
	private TestBrowser admin;
	private TestBrowser investor;
	private String id;

	@BeforeEach
	void createAProfile(@LocalServerPort int port) {
		this.port = port;
		company = new TestBrowser(port).signUpAs("COMPANY");
		admin = new TestBrowser(port).loginAsAdmin();
		investor = new TestBrowser(port).signUpAs("INVESTOR");
		id = (String) json(company.post("/api/v1/companies", profile())).get("id");
	}

	@Test
	void investorsSeeOnlyThePublicInformationOfAVerifiedCompany() {
		approve().expectStatus().isOk().expectBody().jsonPath("$.verificationStatus").isEqualTo("VERIFIED");

		var seen = json(investor.get("/api/v1/companies/" + id));

		assertThat(seen).containsOnlyKeys("id", "name", "sector", "city", "region", "foundedOn", "employeeCount",
				"totalAreaHa", "website");
		assertThat(seen).containsEntry("name", "Ferme du Mbam").containsEntry("employeeCount", 15);
		expectStatus("VERIFIED");
	}

	@Test
	void anUnverifiedCompanyLooksLikeAnUnknownOne() {
		var pending = refusedView(id);
		var unknown = refusedView(UUID.randomUUID().toString());
		reject("Document illisible").expectStatus().isOk();
		var rejected = refusedView(id);

		assertThat(pending).containsEntry("code", "company-not-found").isEqualTo(unknown).isEqualTo(rejected);
	}

	@Test
	void theCompanyReadsTheReasonOfItsRejectionThenSubmitsAgain() {
		reject("  Numéro fiscal illisible  ").expectStatus().isOk();
		company.get(MY_COMPANY).expectBody()
				.jsonPath("$.verificationStatus").isEqualTo("REJECTED")
				.jsonPath("$.rejectionReason").isEqualTo("Numéro fiscal illisible");

		company.put(MY_COMPANY, profile()).expectStatus().isOk().expectBody()
				.jsonPath("$.verificationStatus").isEqualTo("PENDING")
				.jsonPath("$.rejectionReason").isEmpty();
	}

	@ParameterizedTest
	@CsvSource({"name,Autre nom", "legalForm,SARL", "registrationNumber,RC/2", "taxNumber,M2",
			"managerName,Autre responsable", "website,https://autre.example.com"})
	void changingTheIdentityOfAVerifiedCompanyRequiresANewVerification(String field, String value) {
		approve().expectStatus().isOk();
		var changed = profile();
		changed.put(field, value);

		company.put(MY_COMPANY, changed).expectStatus().isOk();

		expectStatus("PENDING");
		refusedView(id);
	}

	@Test
	void otherChangesKeepTheCompanyVerified() {
		approve().expectStatus().isOk();
		var changed = profile();
		changed.put("employeeCount", 20);
		changed.put("phone", "+237690000001");

		company.put(MY_COMPANY, changed).expectStatus().isOk();

		expectStatus("VERIFIED");
	}

	@Test
	void aDecisionIsRefusedIfTheProfileChangedSinceItWasRead() {
		var readVersion = version();
		var changed = profile();
		changed.put("name", "Nom jamais vu par l'administrateur");
		company.put(MY_COMPANY, changed).expectStatus().isOk();

		for (var decision : List.of("approve", "reject")) {
			admin.post(REVIEWS + "/" + id + "/" + decision, Map.of("version", readVersion, "reason", "Motif"))
					.expectStatus().isEqualTo(409).expectBody().jsonPath("$.code").isEqualTo("company-changed");
		}
		expectStatus("PENDING");
	}

	@Test
	void anAdministratorCanWithdrawAVerifiedCompany() {
		approve().expectStatus().isOk();

		reject("Fraude signalée").expectStatus().isOk();

		expectStatus("REJECTED");
		refusedView(id);
	}

	@Test
	void theSameDecisionCannotBeTakenTwice() {
		approve().expectStatus().isOk();
		approve().expectStatus().isEqualTo(409).expectBody().jsonPath("$.code").isEqualTo("decision-already-taken");
		reject("Motif").expectStatus().isOk();
		reject("Motif").expectStatus().isEqualTo(409).expectBody().jsonPath("$.code").isEqualTo("decision-already-taken");
	}

	@Test
	void recordsWhoDecided() {
		approve().expectStatus().isOk();

		var decidedBy = jdbc.queryForObject("select a.email from company c join account a on a.id = c.decided_by "
				+ "where c.id = ?::uuid and c.decided_at is not null", String.class, id);
		assertThat(decidedBy).isEqualTo("admin@example.com");
	}

	@Test
	void aDecisionNeedsAVersionAndARejectionNeedsAReason() {
		admin.post(REVIEWS + "/" + id + "/approve", Map.of()).expectStatus().isBadRequest().expectBody()
				.jsonPath("$.errors[0].field").isEqualTo("version");
		reject("   ").expectStatus().isBadRequest().expectBody()
				.jsonPath("$.errors[0].field").isEqualTo("reason");
		expectStatus("PENDING");
	}

	@Test
	void anAdministratorReadsTheCompleteProfile() {
		admin.get(REVIEWS + "/" + id).expectStatus().isOk().expectBody()
				.jsonPath("$.id").isEqualTo(id)
				.jsonPath("$.taxNumber").isEqualTo("M1")
				.jsonPath("$.verificationStatus").isEqualTo("PENDING");
		admin.get(REVIEWS + "/" + UUID.randomUUID()).expectStatus().isNotFound().expectBody()
				.jsonPath("$.code").isEqualTo("company-not-found");
	}

	@Test
	void listsCompaniesByStatusOnePageAtATime() {
		new TestBrowser(port).signUpAs("COMPANY").post("/api/v1/companies", profile()).expectStatus().isCreated();

		assertThat(listedIds("PENDING")).contains(id).doesNotHaveDuplicates();
		assertThat(listedIds("VERIFIED")).doesNotContain(id);

		var first = json(admin.get(REVIEWS + "?status=PENDING&size=1"));
		var second = json(admin.get(REVIEWS + "?status=PENDING&size=1&page=1"));
		assertThat(items(first)).hasSize(1);
		assertThat(items(second)).hasSize(1).isNotEqualTo(items(first));
		assertThat(first).containsEntry("page", 0).containsEntry("size", 1);
		assertThat((int) first.get("totalItems")).isGreaterThanOrEqualTo(2);
	}

	@ParameterizedTest
	@ValueSource(strings = {"page=-1", "size=0", "size=101", "page=2147483647", "status=INCONNU"})
	void refusesInvalidListParameters(String parameter) {
		admin.get(REVIEWS + "?" + parameter).expectStatus().isBadRequest();
	}

	@Test
	void onlyAdministratorsVerifyCompanies() {
		for (var browser : List.of(company, investor)) {
			expectRefused(browser.get(REVIEWS), 403);
			expectRefused(browser.get(REVIEWS + "/" + id), 403);
			expectRefused(browser.post(REVIEWS + "/" + id + "/approve", Map.of("version", 0)), 403);
			expectRefused(browser.post(REVIEWS + "/" + id + "/reject", Map.of("version", 0, "reason", "Motif")), 403);
		}
		expectRefused(new TestBrowser(port).get(REVIEWS), 401);
		expectStatus("PENDING");
	}

	@Test
	void onlyInvestorsUseThePublicView() {
		approve().expectStatus().isOk();

		expectRefused(company.get("/api/v1/companies/" + id), 403);
		expectRefused(new TestBrowser(port).get("/api/v1/companies/" + id), 401);
	}

	private RestTestClient.ResponseSpec approve() {
		return admin.post(REVIEWS + "/" + id + "/approve", Map.of("version", version()));
	}

	private RestTestClient.ResponseSpec reject(String reason) {
		return admin.post(REVIEWS + "/" + id + "/reject", Map.of("version", version(), "reason", reason));
	}

	private Object version() {
		return json(admin.get(REVIEWS + "/" + id)).get("version");
	}

	private void expectStatus(String status) {
		company.get(MY_COMPANY).expectBody().jsonPath("$.verificationStatus").isEqualTo(status);
	}

	private Map<String, Object> refusedView(String companyId) {
		var response = investor.get("/api/v1/companies/" + companyId).expectStatus().isNotFound();
		return body(response);
	}

	private List<Object> listedIds(String status) {
		var ids = new ArrayList<Object>();
		for (var page = 0;; page++) {
			var items = items(json(admin.get(REVIEWS + "?status=" + status + "&size=100&page=" + page)));
			if (items.isEmpty()) {
				return ids;
			}
			items.forEach(item -> ids.add(item.get("id")));
		}
	}

	@SuppressWarnings("unchecked")
	private static List<Map<String, Object>> items(Map<String, Object> page) {
		return (List<Map<String, Object>>) page.get("items");
	}

	private static void expectRefused(RestTestClient.ResponseSpec response, int status) {
		response.expectStatus().isEqualTo(status);
	}

	private static Map<String, Object> json(RestTestClient.ResponseSpec response) {
		return body(response.expectStatus().is2xxSuccessful());
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> body(RestTestClient.ResponseSpec response) {
		return response.expectBody(Map.class).returnResult().getResponseBody();
	}

	private static Map<String, Object> profile() {
		var profile = new HashMap<String, Object>();
		profile.put("name", "Ferme du Mbam");
		profile.put("legalForm", "GIC");
		profile.put("sector", "LIVESTOCK");
		profile.put("subSector", "Poulets");
		profile.put("foundedOn", "2022-03-15");
		profile.put("registrationNumber", "RC/1");
		profile.put("taxNumber", "M1");
		profile.put("city", "Bafia");
		profile.put("region", "CENTRE");
		profile.put("phone", "+237690000000");
		profile.put("email", "ferme@example.com");
		profile.put("website", "https://www.example.com");
		profile.put("managerName", "Responsable Exemple");
		profile.put("employeeCount", 15);
		profile.put("totalAreaHa", 20.5);
		return profile;
	}
}
