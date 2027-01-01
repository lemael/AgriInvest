package com.agriinvest.livestock;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Arrays;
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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class LivestockFarmIT {

	private static final String FARMS = "/api/v1/livestock-farms";

	private int port;
	private TestBrowser company;

	@BeforeEach
	void signUpACompanyWithAProfile(@LocalServerPort int port) {
		this.port = port;
		company = companyWithProfile();
	}

	/** Le profil n'est pas encore vérifié : cela n'empêche pas de saisir ses élevages. */
	@Test
	void createsThenReadsACompleteFarm() {
		var created = company.post(FARMS, completeFarm()).expectStatus().isCreated();
		var id = expectCompleteFarm(created);

		expectCompleteFarm(company.get(FARMS + "/" + id).expectStatus().isOk());
	}

	@Test
	void onlyTheNameAndTheSpeciesAreRequired() {
		company.post(FARMS, minimalFarm("  Ferme Nord  ")).expectStatus().isCreated().expectBody()
				.jsonPath("$.name").isEqualTo("Ferme Nord")
				.jsonPath("$.breedCodes.length()").isEqualTo(0)
				.jsonPath("$.managerName").isEmpty();
	}

	@Test
	void updateReplacesTheFarm() {
		var id = createFarm(company, completeFarm());
		var changed = minimalFarm("Nouveau nom");
		changed.put("speciesCodes", List.of("PIG", "GOAT"));

		company.put(FARMS + "/" + id, changed).expectStatus().isOk();

		company.get(FARMS + "/" + id).expectBody()
				.jsonPath("$.id").isEqualTo(id)
				.jsonPath("$.name").isEqualTo("Nouveau nom")
				.jsonPath("$.speciesCodes").isEqualTo(List.of("GOAT", "PIG"))
				.jsonPath("$.breedCodes.length()").isEqualTo(0)
				.jsonPath("$.animalCapacity").isEmpty();
	}

	@Test
	void listsOnlyItsOwnFarmsOnePageAtATime() {
		for (var name : List.of("Ferme C", "Ferme A", "Ferme B")) {
			createFarm(company, minimalFarm(name));
		}
		createFarm(companyWithProfile(), minimalFarm("Ferme d'une autre entreprise"));

		company.get(FARMS + "?size=2").expectStatus().isOk().expectBody()
				.jsonPath("$.items[*].name").isEqualTo(List.of("Ferme A", "Ferme B"))
				.jsonPath("$.totalItems").isEqualTo(3);
		company.get(FARMS + "?size=2&page=1").expectBody()
				.jsonPath("$.items[*].name").isEqualTo(List.of("Ferme C"));
	}

	@ParameterizedTest
	@ValueSource(strings = {"page=-1", "size=0", "size=101", "page=2147483647"})
	void refusesInvalidListParameters(String parameter) {
		company.get(FARMS + "?" + parameter).expectStatus().isBadRequest();
	}

	@Test
	void theFarmOfAnotherCompanyLooksLikeAnUnknownOne() {
		var id = createFarm(company, minimalFarm("Ferme A"));
		var other = companyWithProfile();

		for (var farm : List.of(id, UUID.randomUUID().toString())) {
			expectRefused(other.get(FARMS + "/" + farm), 404, "livestock-farm-not-found");
			expectRefused(other.put(FARMS + "/" + farm, minimalFarm("Volée")), 404, "livestock-farm-not-found");
		}
		company.get(FARMS + "/" + id).expectBody().jsonPath("$.name").isEqualTo("Ferme A");
	}

	@Test
	void aCompanyProfileIsNeededFirst() {
		var withoutProfile = new TestBrowser(port).signUpAs("COMPANY");

		expectRefused(withoutProfile.post(FARMS, minimalFarm("Ferme")), 404, "company-not-found");
		expectRefused(withoutProfile.get(FARMS), 404, "company-not-found");
	}

	@Test
	void onlyCompaniesHaveAccess() {
		var id = createFarm(company, minimalFarm("Ferme A"));

		expectNoAccess(new TestBrowser(port).signUpAs("INVESTOR"), id, 403, "access-denied");
		expectNoAccess(new TestBrowser(port).loginAsAdmin(), id, 403, "access-denied");
		expectNoAccess(new TestBrowser(port), id, 401, "not-authenticated");
	}

	static Stream<Arguments> inconsistentAnimals() {
		return Stream.of(
				Arguments.of(List.of("DRAGON"), List.of(), "unknown-species"),
				Arguments.of(List.of("CHICKEN"), List.of("INCONNUE"), "unknown-breed"),
				Arguments.of(List.of("PIG"), List.of("COBB_500"), "breed-species-mismatch"));
	}

	@ParameterizedTest
	@MethodSource("inconsistentAnimals")
	void refusesInconsistentAnimals(List<String> species, List<String> breeds, String code) {
		var id = createFarm(company, minimalFarm("Ferme A"));
		var farm = minimalFarm("Ferme B");
		farm.put("speciesCodes", species);
		farm.put("breedCodes", breeds);

		expectRefused(company.post(FARMS, farm), 422, code);
		expectRefused(company.put(FARMS + "/" + id, farm), 422, code);
		company.get(FARMS).expectBody().jsonPath("$.items[*].name").isEqualTo(List.of("Ferme A"));
	}

	static Stream<Arguments> invalidValues() {
		return Stream.of(
				Arguments.of("name", "   "),
				Arguments.of("name", "a".repeat(201)),
				Arguments.of("speciesCodes", null),
				Arguments.of("speciesCodes", List.of()),
				Arguments.of("speciesCodes", Arrays.asList("CHICKEN", null)),
				Arguments.of("breedCodes", Arrays.asList("COBB_500", null)),
				Arguments.of("buildingCount", -1),
				Arguments.of("animalCapacity", 0),
				Arguments.of("areaHa", 0),
				Arguments.of("areaHa", 1.234),
				Arguments.of("managerName", "a".repeat(201)),
				Arguments.of("startedOn", LocalDate.now().plusDays(2).toString()));
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void namesTheInvalidField(String field, Object value) {
		var farm = completeFarm();
		farm.put(field, value);

		var body = company.post(FARMS, farm).expectStatus().isBadRequest().expectBody()
				.jsonPath("$.code").isEqualTo("validation-failed")
				.jsonPath("$.errors.length()").isEqualTo(1);
		body.jsonPath("$.errors[0].field").value(String.class, name -> assertThat(name).startsWith(field));
	}

	@Test
	void updateIsValidatedToo() {
		var id = createFarm(company, minimalFarm("Ferme A"));

		company.put(FARMS + "/" + id, minimalFarm(" ")).expectStatus().isBadRequest();
	}

	@Test
	void refusesAnUnknownFarmingMode() {
		var farm = completeFarm();
		farm.put("farmingMode", "INCONNU");

		company.post(FARMS, farm).expectStatus().isBadRequest();
	}

	private TestBrowser companyWithProfile() {
		var browser = new TestBrowser(port).signUpAs("COMPANY");
		browser.post("/api/v1/companies", Map.of("name", "AgroPlus", "legalForm", "GIC", "sector", "LIVESTOCK",
				"city", "Bafia", "region", "Centre")).expectStatus().isCreated();
		return browser;
	}

	private static void expectNoAccess(TestBrowser browser, String id, int status, String code) {
		expectRefused(browser.post(FARMS, minimalFarm("Ferme")), status, code);
		expectRefused(browser.get(FARMS), status, code);
		expectRefused(browser.get(FARMS + "/" + id), status, code);
		expectRefused(browser.put(FARMS + "/" + id, minimalFarm("Ferme")), status, code);
	}

	private static void expectRefused(RestTestClient.ResponseSpec response, int status, String code) {
		response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
	}

	private static String createFarm(TestBrowser browser, Map<String, Object> farm) {
		return (String) browser.post(FARMS, farm).expectStatus().isCreated().expectBody(Map.class).returnResult()
				.getResponseBody().get("id");
	}

	private static String expectCompleteFarm(RestTestClient.ResponseSpec response) {
		@SuppressWarnings("unchecked")
		Map<String, Object> farm = response.expectBody(Map.class).returnResult().getResponseBody();
		var id = (String) farm.remove("id");
		assertThat(id).isNotNull();
		assertThat(farm).isEqualTo(completeFarm());
		return id;
	}

	private static Map<String, Object> minimalFarm(String name) {
		var farm = new HashMap<String, Object>();
		farm.put("name", name);
		farm.put("speciesCodes", List.of("CHICKEN"));
		return farm;
	}

	private static Map<String, Object> completeFarm() {
		var farm = minimalFarm("Ferme du Mbam");
		farm.put("speciesCodes", List.of("CATTLE", "CHICKEN"));
		farm.put("breedCodes", List.of("COBB_500", "HOLSTEIN"));
		farm.put("farmingMode", "SEMI_INTENSIVE");
		farm.put("buildingCount", 4);
		farm.put("areaHa", 2.25);
		farm.put("animalCapacity", 5000);
		farm.put("managerName", "Responsable Exemple");
		farm.put("startedOn", "2024-02-01");
		return farm;
	}
}
