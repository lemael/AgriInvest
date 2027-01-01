package com.agriinvest.livestock;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;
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
class AnimalBatchIT {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Africa/Douala"));

	private int port;
	private TestBrowser company;
	private String farmId;
	private String batches;

	@BeforeEach
	void createAFarm(@LocalServerPort int port) {
		this.port = port;
		company = LivestockTestData.companyWithProfile(port);
		farmId = LivestockTestData.createFarm(company, "CHICKEN", "PIG");
		batches = "/api/v1/livestock-farms/" + farmId + "/animal-batches";
	}

	@Test
	void createsThenReadsACompleteBatch() {
		var id = expectCompleteBatch(company.post(batches, completeBatch()).expectStatus().isCreated());

		expectCompleteBatch(company.get("/api/v1/animal-batches/" + id).expectStatus().isOk());
	}

	@Test
	void onlyTheEssentialInformationIsRequired() {
		company.post(batches, minimalBatch("  LOT-001  ")).expectStatus().isCreated().expectBody()
				.jsonPath("$.name").isEqualTo("LOT-001")
				.jsonPath("$.currentCount").isEqualTo(1000)
				.jsonPath("$.status").isEqualTo("GROWING")
				.jsonPath("$.ageDays").isEmpty()
				.jsonPath("$.breedCode").isEmpty();
	}

	@Test
	void updateReplacesTheBatch() {
		var id = createBatch(completeBatch());
		var changed = minimalBatch("LOT-002");
		changed.put("speciesCode", "PIG");
		changed.put("stage", "BREEDING");
		changed.put("initialCount", 20);

		company.put("/api/v1/animal-batches/" + id, changed).expectStatus().isOk();

		company.get("/api/v1/animal-batches/" + id).expectBody()
				.jsonPath("$.name").isEqualTo("LOT-002")
				.jsonPath("$.speciesCode").isEqualTo("PIG")
				.jsonPath("$.status").isEqualTo("BREEDING")
				.jsonPath("$.currentCount").isEqualTo(20)
				.jsonPath("$.breedCode").isEmpty();
	}

	@Test
	void listsTheBatchesOfTheFarmFromTheMostRecentArrival() {
		for (var daysAgo : List.of(20, 5, 10)) {
			var batch = minimalBatch("Arrivé il y a " + daysAgo + " jours");
			batch.put("arrivedOn", TODAY.minusDays(daysAgo).toString());
			createBatch(batch);
		}
		var otherFarm = LivestockTestData.createFarm(company, "CHICKEN");
		company.post("/api/v1/livestock-farms/" + otherFarm + "/animal-batches", minimalBatch("Autre élevage"))
				.expectStatus().isCreated();

		company.get(batches + "?size=2").expectStatus().isOk().expectBody()
				.jsonPath("$.items[*].name").isEqualTo(List.of("Arrivé il y a 5 jours", "Arrivé il y a 10 jours"))
				.jsonPath("$.totalItems").isEqualTo(3);
		company.get(batches + "?size=101").expectStatus().isBadRequest();
	}

	@Test
	void theBatchOfAnotherCompanyLooksLikeAnUnknownOne() {
		var id = createBatch(minimalBatch("LOT-001"));
		var other = LivestockTestData.companyWithProfile(port);

		for (var farm : List.of(farmId, UUID.randomUUID().toString())) {
			var uri = "/api/v1/livestock-farms/" + farm + "/animal-batches";
			expectRefused(other.get(uri), 404, "livestock-farm-not-found");
			expectRefused(other.post(uri, minimalBatch("Volé")), 404, "livestock-farm-not-found");
		}
		for (var batch : List.of(id, UUID.randomUUID().toString())) {
			var uri = "/api/v1/animal-batches/" + batch;
			expectRefused(other.get(uri), 404, "animal-batch-not-found");
			expectRefused(other.put(uri, minimalBatch("Volé")), 404, "animal-batch-not-found");
		}
		company.get("/api/v1/animal-batches/" + id).expectBody().jsonPath("$.name").isEqualTo("LOT-001");
	}

	@Test
	void onlyCompaniesHaveAccess() {
		var batch = "/api/v1/animal-batches/" + createBatch(minimalBatch("LOT-001"));

		for (var browser : List.of(new TestBrowser(port).signUpAs("INVESTOR"), new TestBrowser(port).loginAsAdmin())) {
			expectRefused(browser.get(batches), 403, "access-denied");
			expectRefused(browser.post(batches, minimalBatch("LOT-002")), 403, "access-denied");
			expectRefused(browser.get(batch), 403, "access-denied");
			expectRefused(browser.put(batch, minimalBatch("LOT-002")), 403, "access-denied");
		}
		expectRefused(new TestBrowser(port).get(batch), 401, "not-authenticated");
	}

	static Stream<Arguments> inconsistentAnimals() {
		return Stream.of(
				Arguments.of("DRAGON", null, "unknown-species"),
				Arguments.of("GOAT", null, "species-not-in-farm"),
				Arguments.of("CHICKEN", "INCONNUE", "unknown-breed"),
				Arguments.of("PIG", "COBB_500", "breed-species-mismatch"));
	}

	@ParameterizedTest
	@MethodSource("inconsistentAnimals")
	void refusesInconsistentAnimals(String species, String breed, String code) {
		var id = createBatch(minimalBatch("LOT-001"));
		var batch = minimalBatch("LOT-002");
		batch.put("speciesCode", species);
		batch.put("breedCode", breed);

		expectRefused(company.post(batches, batch), 422, code);
		expectRefused(company.put("/api/v1/animal-batches/" + id, batch), 422, code);
	}

	@Test
	void aFarmKeepsTheSpeciesOfItsBatches() {
		createBatch(minimalBatch("LOT-001"));
		var farm = "/api/v1/livestock-farms/" + farmId;

		expectRefused(company.put(farm, Map.of("name", "Ferme", "speciesCodes", List.of("PIG"))), 409, "species-in-use");
		company.put(farm, Map.of("name", "Ferme", "speciesCodes", List.of("CHICKEN"))).expectStatus().isOk();
	}

	static Stream<Arguments> invalidValues() {
		return Stream.of(
				Arguments.of("name", " "),
				Arguments.of("name", "a".repeat(101)),
				Arguments.of("speciesCode", null),
				Arguments.of("category", "a".repeat(201)),
				Arguments.of("stage", null),
				Arguments.of("initialCount", null),
				Arguments.of("initialCount", 0),
				Arguments.of("arrivedOn", null),
				Arguments.of("arrivedOn", TODAY.plusDays(1).toString()),
				Arguments.of("ageAtArrivalDays", -1),
				Arguments.of("averageWeightKg", 0),
				Arguments.of("averageWeightKg", 1.2345),
				Arguments.of("origin", "a".repeat(201)),
				Arguments.of("unitPurchasePrice", -1),
				// Le franc CFA n'a pas de décimales.
				Arguments.of("unitPurchasePrice", 500.5));
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void namesTheInvalidField(String field, Object value) {
		var batch = completeBatch();
		batch.put(field, value);

		company.post(batches, batch).expectStatus().isBadRequest().expectBody()
				.jsonPath("$.code").isEqualTo("validation-failed")
				.jsonPath("$.errors.length()").isEqualTo(1)
				.jsonPath("$.errors[0].field").isEqualTo(field);
	}

	private String createBatch(Map<String, Object> batch) {
		return LivestockTestData.id(company.post(batches, batch));
	}

	private static String expectCompleteBatch(RestTestClient.ResponseSpec response) {
		@SuppressWarnings("unchecked")
		Map<String, Object> batch = response.expectBody(Map.class).returnResult().getResponseBody();
		var id = (String) batch.remove("id");
		assertThat(batch.remove("farmId")).isNotNull();
		assertThat(batch.remove("currentCount")).isEqualTo(1000);
		assertThat(batch.remove("status")).isEqualTo("GROWING");
		assertThat(batch.remove("currency")).isEqualTo("XAF");
		// Arrivés il y a 20 jours, à l'âge d'un jour.
		assertThat(batch.remove("ageDays")).isEqualTo(21);
		assertThat(batch).isEqualTo(completeBatch());
		return id;
	}

	private static void expectRefused(RestTestClient.ResponseSpec response, int status, String code) {
		response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
	}

	private static Map<String, Object> minimalBatch(String name) {
		return LivestockTestData.batch(name, 1000, TODAY.minusDays(20));
	}

	private static Map<String, Object> completeBatch() {
		var batch = new HashMap<>(minimalBatch("LOT-001"));
		batch.put("breedCode", "COBB_500");
		batch.put("category", "Poulet de chair");
		batch.put("sex", "MIXED");
		batch.put("ageAtArrivalDays", 1);
		batch.put("averageWeightKg", 1.25);
		batch.put("origin", "Fournisseur de poussins");
		batch.put("unitPurchasePrice", 500);
		return batch;
	}
}
