package com.agriinvest.project;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import com.agriinvest.IntegrationTest;
import com.agriinvest.TestBrowser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class ProjectCatalogIT {

	private static final String CATALOG = "/api/v1/projects";
	private static final String MY_PROJECTS = "/api/v1/companies/me/projects";

	/** Montant propre à chaque test : la base est partagée avec les autres tests. */
	private final long amount = ThreadLocalRandom.current().nextLong(1_000_000_000L, 900_000_000_000L);

	private int port;
	private TestBrowser investor;
	private Company farm;

	@BeforeEach
	void createAVerifiedCompany(@LocalServerPort int port) {
		this.port = port;
		investor = new TestBrowser(port).signUpAs("INVESTOR");
		farm = createCompany("LIVESTOCK", "WEST");
		farm.decide("approve");
	}

	@Test
	void investorsReadAPublishedProjectWithItsCompany() {
		var id = farm.publish("Poulailler", amount);

		var project = body(investor.get(CATALOG + "/" + id).expectStatus().isOk());

		assertThat(project).containsOnlyKeys("id", "title", "description", "fundingNeed", "publishedAt", "company");
		assertThat(project).containsEntry("title", "Poulailler").containsEntry("description", "Agrandir l'élevage.");
		assertThat(map(project.get("fundingNeed"))).containsEntry("amount", amount).containsEntry("durationMonths", 12)
				.containsKeys("totalToRepay", "expenses");
		// Seulement les informations publiques de l'entreprise (ADR-0006).
		assertThat(map(project.get("company"))).containsOnlyKeys("id", "name", "sector", "city", "region", "foundedOn",
				"employeeCount", "totalAreaHa", "website").containsEntry("name", "AgroPlus");
	}

	@Test
	void listsTheMostRecentProjectsFirstOnePageAtATime() {
		for (var title : List.of("Premier", "Deuxième", "Troisième")) {
			farm.publish(title, amount);
		}

		search("size=2").expectBody()
				.jsonPath("$.items[*].title").isEqualTo(List.of("Troisième", "Deuxième"))
				.jsonPath("$.items[0].company.name").isEqualTo("AgroPlus")
				.jsonPath("$.totalItems").isEqualTo(3);
		search("size=2&page=1").expectBody().jsonPath("$.items[*].title").isEqualTo(List.of("Premier"));
	}

	@Test
	void hidesDraftsAndWithdrawnProjects() {
		var draft = farm.draft("Brouillon", amount);
		var withdrawn = farm.publish("Retiré", amount);
		farm.browser.post(MY_PROJECTS + "/" + withdrawn + "/withdraw").expectStatus().isOk();

		assertThat(titles("")).isEmpty();
		for (var id : List.of(draft, withdrawn, UUID.randomUUID().toString())) {
			expectRefused(investor.get(CATALOG + "/" + id), 404, "project-not-found");
		}
	}

	@Test
	void hidesTheProjectsOfACompanyThatLostItsVerification() {
		var id = farm.publish("Poulailler", amount);
		farm.decide("reject");

		assertThat(titles("")).isEmpty();
		assertThat(titles("companyId=" + farm.id)).isEmpty();
		expectRefused(investor.get(CATALOG + "/" + id), 404, "project-not-found");

		farm.decide("approve");
		assertThat(titles("")).containsExactly("Poulailler");
	}

	@Test
	void filtersBySectorRegionAndCompany() {
		var field = createCompany("AGRICULTURE", "FAR_NORTH");
		field.decide("approve");
		farm.publish("Poulailler", amount);
		field.publish("Maïs", amount);

		assertThat(titles("")).containsExactly("Maïs", "Poulailler");
		assertThat(titles("sector=AGRICULTURE")).containsExactly("Maïs");
		assertThat(titles("region=WEST")).containsExactly("Poulailler");
		assertThat(titles("region=WEST&sector=AGRICULTURE")).isEmpty();
		assertThat(titles("companyId=" + field.id)).containsExactly("Maïs");
		assertThat(titles("companyId=" + field.id + "&region=WEST")).isEmpty();
	}

	@Test
	void filtersByAmount() {
		farm.publish("Petit", amount);
		farm.publish("Grand", amount + 10);
		var mine = "companyId=" + farm.id;

		assertThat(list(mine + "&minAmount=" + amount)).containsExactly("Grand", "Petit");
		assertThat(list(mine + "&minAmount=" + (amount + 1))).containsExactly("Grand");
		assertThat(list(mine + "&maxAmount=" + (amount + 9))).containsExactly("Petit");
		assertThat(list(mine + "&maxAmount=" + (amount + 10))).containsExactly("Grand", "Petit");
	}

	@Test
	void filtersByDurationAndRepaymentMode() {
		farm.publish("Court", amount, 6, "AT_END");
		farm.publish("Long", amount, 24, "MONTHLY");

		assertThat(titles("maxDurationMonths=6")).containsExactly("Court");
		assertThat(titles("maxDurationMonths=24")).containsExactly("Long", "Court");
		assertThat(titles("repaymentMode=MONTHLY")).containsExactly("Long");
		assertThat(titles("repaymentMode=MONTHLY&maxDurationMonths=23")).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = {"page=-1", "size=0", "size=101", "sector=INCONNU", "region=Ouest", "repaymentMode=INCONNU",
			"minAmount=-1", "maxAmount=abc", "maxDurationMonths=0", "companyId=abc"})
	void refusesInvalidFilters(String filter) {
		investor.get(CATALOG + "?" + filter).expectStatus().isBadRequest();
	}

	@Test
	void namesTheInvalidFilterWithoutRepeatingItsValue() {
		var error = body(investor.get(CATALOG + "?region=valeur-recue").expectStatus().isBadRequest());

		assertThat(error).containsEntry("code", "validation-failed")
				.containsEntry("errors", List.of(Map.of("field", "region", "message", "Cette valeur est invalide.")));
	}

	@ParameterizedTest
	@CsvSource({"COMPANY", "ADMIN"})
	void onlyInvestorsReadTheCatalog(String role) {
		var id = farm.publish("Poulailler", amount);
		var browser = role.equals("ADMIN") ? new TestBrowser(port).loginAsAdmin() : farm.browser;

		expectRefused(browser.get(CATALOG), 403, "access-denied");
		expectRefused(browser.get(CATALOG + "/" + id), 403, "access-denied");
		expectRefused(new TestBrowser(port).get(CATALOG), 401, "not-authenticated");
	}

	/** Recherche limitée aux projets de ce test. */
	private RestTestClient.ResponseSpec search(String filters) {
		return investor.get(CATALOG + "?minAmount=" + amount + "&maxAmount=" + amount + "&" + filters)
				.expectStatus().isOk();
	}

	private List<Object> titles(String filters) {
		return titles(search(filters));
	}

	private List<Object> list(String filters) {
		return titles(investor.get(CATALOG + "?" + filters).expectStatus().isOk());
	}

	private static List<Object> titles(RestTestClient.ResponseSpec response) {
		return ((List<?>) body(response).get("items")).stream().map(item -> map(item).get("title")).toList();
	}

	private static void expectRefused(RestTestClient.ResponseSpec response, int status, String code) {
		response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
	}

	private static Map<String, Object> body(RestTestClient.ResponseSpec response) {
		return map(response.expectBody(Map.class).returnResult().getResponseBody());
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> map(Object value) {
		return (Map<String, Object>) value;
	}

	private Company createCompany(String sector, String region) {
		var browser = new TestBrowser(port).signUpAs("COMPANY");
		var created = browser.post("/api/v1/companies", Map.of("name", "AgroPlus", "legalForm", "GIC", "sector", sector,
				"city", "Ville", "region", region, "taxNumber", "M1")).expectStatus().isCreated();
		return new Company(browser, new TestBrowser(port).loginAsAdmin(), (String) body(created).get("id"));
	}

	private record Company(TestBrowser browser, TestBrowser admin, String id) {

		void decide(String decision) {
			var review = "/api/v1/admin/companies/" + id;
			var version = body(admin.get(review).expectStatus().isOk()).get("version");
			admin.post(review + "/" + decision, Map.of("version", version, "reason", "Motif")).expectStatus().isOk();
		}

		String draft(String title, long amount) {
			return draft(title, amount, 12, "AT_END");
		}

		String publish(String title, long amount) {
			return publish(title, amount, 12, "AT_END");
		}

		String publish(String title, long amount, int durationMonths, String repaymentMode) {
			var project = draft(title, amount, durationMonths, repaymentMode);
			browser.post(MY_PROJECTS + "/" + project + "/publish").expectStatus().isOk();
			return project;
		}

		private String draft(String title, long amount, int durationMonths, String repaymentMode) {
			var project = (String) body(browser.post(MY_PROJECTS,
					Map.of("title", title, "description", "Agrandir l'élevage.")).expectStatus().isCreated()).get("id");
			var need = new HashMap<>(FundingNeedIT.need());
			need.putAll(Map.of("amount", amount, "durationMonths", durationMonths, "repaymentMode", repaymentMode,
					"expenses", List.of(Map.of("label", "Poussins", "amount", amount))));
			browser.put(MY_PROJECTS + "/" + project + "/funding-need", need).expectStatus().isOk();
			return project;
		}
	}
}
