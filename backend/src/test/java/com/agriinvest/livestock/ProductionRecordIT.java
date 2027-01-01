package com.agriinvest.livestock;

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
class ProductionRecordIT {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Africa/Douala"));
	private static final LocalDate ARRIVAL = TODAY.minusDays(20);

	private int port;
	private TestBrowser company;
	private String farmId;
	private String chickens;

	@BeforeEach
	void createABatchOf100Chickens(@LocalServerPort int port) {
		this.port = port;
		company = LivestockTestData.companyWithProfile(port);
		farmId = LivestockTestData.createFarm(company, "CHICKEN", "CATTLE");
		chickens = createBatch("CHICKEN");
	}

	@Test
	void recordsEggs() {
		var eggs = record("EGGS", "quantity", 80, "lostQuantity", 3);

		company.post(records(chickens), eggs).expectStatus().isCreated().expectBody()
				.jsonPath("$.id").isNotEmpty()
				.jsonPath("$.batchId").isEqualTo(chickens)
				.jsonPath("$.type").isEqualTo("EGGS")
				.jsonPath("$.producedOn").isEqualTo(TODAY.toString())
				.jsonPath("$.quantity").isEqualTo(80)
				.jsonPath("$.lostQuantity").isEqualTo(3)
				.jsonPath("$.averageWeightKg").isEmpty()
				.jsonPath("$.cancelledAt").isEmpty();
	}

	@Test
	void recordsMilk() {
		company.post(records(createBatch("CATTLE")), record("MILK", "quantity", 12.5, "quality", "  Bonne  "))
				.expectStatus().isCreated().expectBody()
				.jsonPath("$.quantity").isEqualTo(12.5)
				.jsonPath("$.quality").isEqualTo("Bonne");
	}

	@Test
	void recordsAWeighing() {
		company.post(records(chickens), record("WEIGHING", "averageWeightKg", 1.25, "readyCount", 100))
				.expectStatus().isCreated().expectBody()
				.jsonPath("$.averageWeightKg").isEqualTo(1.25)
				.jsonPath("$.readyCount").isEqualTo(100)
				.jsonPath("$.quantity").isEmpty();
	}

	@Test
	void productionDoesNotChangeTheNumberOfAnimals() {
		company.post(records(chickens), record("EGGS", "quantity", 80)).expectStatus().isCreated();

		company.get("/api/v1/animal-batches/" + chickens).expectBody().jsonPath("$.currentCount").isEqualTo(100);
	}

	static Stream<Arguments> inconsistentRecords() {
		return Stream.of(
				Arguments.of(record("EGGS"), "production-fields-mismatch"),
				Arguments.of(record("EGGS", "quantity", 10.5), "production-fields-mismatch"),
				Arguments.of(record("EGGS", "quantity", 10, "lostQuantity", 1.5), "production-fields-mismatch"),
				Arguments.of(record("EGGS", "quantity", 10, "averageWeightKg", 1), "production-fields-mismatch"),
				Arguments.of(record("EGGS", "quantity", 10, "readyCount", 1), "production-fields-mismatch"),
				Arguments.of(record("WEIGHING"), "production-fields-mismatch"),
				Arguments.of(record("WEIGHING", "averageWeightKg", 1, "quantity", 10), "production-fields-mismatch"),
				Arguments.of(record("WEIGHING", "averageWeightKg", 1, "lostQuantity", 1), "production-fields-mismatch"),
				Arguments.of(record("EGGS", "quantity", 10, "lostQuantity", 11), "lost-quantity-too-high"),
				Arguments.of(record("WEIGHING", "averageWeightKg", 1, "readyCount", 101), "not-enough-animals"),
				Arguments.of(record("MILK", "quantity", 10), "product-species-mismatch"),
				Arguments.of(record("EGGS", "quantity", 10, "producedOn", ARRIVAL.minusDays(1).toString()),
						"date-before-arrival"));
	}

	@ParameterizedTest
	@MethodSource("inconsistentRecords")
	void refusesInconsistentRecords(Map<String, Object> record, String code) {
		expectRefused(company.post(records(chickens), record), 422, code);
		company.get(records(chickens)).expectBody().jsonPath("$.totalItems").isEqualTo(0);
	}

	@Test
	void cattleDoNotLayEggs() {
		expectRefused(company.post(records(createBatch("CATTLE")), record("EGGS", "quantity", 10)), 422,
				"product-species-mismatch");
	}

	static Stream<Arguments> invalidValues() {
		return Stream.of(
				Arguments.of("type", null),
				Arguments.of("producedOn", null),
				Arguments.of("producedOn", TODAY.plusDays(1).toString()),
				Arguments.of("quantity", 0),
				Arguments.of("quantity", 1.234),
				Arguments.of("lostQuantity", -1),
				Arguments.of("averageWeightKg", 0),
				Arguments.of("readyCount", -1),
				Arguments.of("quality", "a".repeat(201)));
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void namesTheInvalidField(String field, Object value) {
		var record = record("EGGS", "quantity", 10);
		record.put(field, value);

		company.post(records(chickens), record).expectStatus().isBadRequest().expectBody()
				.jsonPath("$.code").isEqualTo("validation-failed")
				.jsonPath("$.errors.length()").isEqualTo(1)
				.jsonPath("$.errors[0].field").isEqualTo(field);
	}

	@Test
	void aCancelledRecordStaysVisible() {
		var id = LivestockTestData.id(company.post(records(chickens), record("EGGS", "quantity", 80)));

		company.post(cancel(id)).expectStatus().isOk().expectBody().jsonPath("$.cancelledAt").isNotEmpty();

		company.get(records(chickens)).expectBody()
				.jsonPath("$.items[0].id").isEqualTo(id)
				.jsonPath("$.items[0].cancelledAt").isNotEmpty();
		expectRefused(company.post(cancel(id)), 409, "production-record-cancelled");
	}

	@Test
	void theBatchStaysConsistentWithItsProduction() {
		var id = LivestockTestData.id(company.post(records(chickens),
				record("EGGS", "quantity", 80, "producedOn", ARRIVAL.plusDays(1).toString())));
		var uri = "/api/v1/animal-batches/" + chickens;
		var laterArrival = LivestockTestData.batch("LOT-001", 100, TODAY);
		var otherSpecies = LivestockTestData.batch("LOT-001", 100, ARRIVAL);
		otherSpecies.put("speciesCode", "CATTLE");

		expectRefused(company.put(uri, laterArrival), 422, "date-before-arrival");
		expectRefused(company.put(uri, otherSpecies), 409, "batch-in-use");

		company.post(cancel(id)).expectStatus().isOk();
		company.put(uri, laterArrival).expectStatus().isOk();
		company.put(uri, otherSpecies).expectStatus().isOk();
	}

	@Test
	void listsRecordsFromTheMostRecent() {
		for (var daysAgo : List.of(3, 1, 2)) {
			company.post(records(chickens), record("EGGS", "quantity", daysAgo, "producedOn",
					TODAY.minusDays(daysAgo).toString())).expectStatus().isCreated();
		}

		company.get(records(chickens) + "?size=2").expectStatus().isOk().expectBody()
				.jsonPath("$.items[0].quantity").isEqualTo(1)
				.jsonPath("$.items[1].quantity").isEqualTo(2)
				.jsonPath("$.items.length()").isEqualTo(2)
				.jsonPath("$.totalItems").isEqualTo(3);
		company.get(records(chickens) + "?size=0").expectStatus().isBadRequest();
	}

	@Test
	void onlyTheOwnerHasAccess() {
		var id = LivestockTestData.id(company.post(records(chickens), record("EGGS", "quantity", 80)));
		var other = LivestockTestData.companyWithProfile(port);

		expectRefused(other.get(records(chickens)), 404, "animal-batch-not-found");
		expectRefused(other.post(records(chickens), record("EGGS", "quantity", 1)), 404, "animal-batch-not-found");
		expectRefused(other.post(cancel(id)), 404, "production-record-not-found");
		expectRefused(other.post(cancel(UUID.randomUUID().toString())), 404, "production-record-not-found");
		for (var browser : List.of(new TestBrowser(port).signUpAs("INVESTOR"), new TestBrowser(port).loginAsAdmin())) {
			expectRefused(browser.get(records(chickens)), 403, "access-denied");
			expectRefused(browser.post(records(chickens), record("EGGS", "quantity", 1)), 403, "access-denied");
			expectRefused(browser.post(cancel(id)), 403, "access-denied");
		}
		expectRefused(new TestBrowser(port).get(records(chickens)), 401, "not-authenticated");
	}

	private String createBatch(String species) {
		var batch = LivestockTestData.batch("LOT-001", 100, ARRIVAL);
		batch.put("speciesCode", species);
		return LivestockTestData.id(company.post("/api/v1/livestock-farms/" + farmId + "/animal-batches", batch));
	}

	private static String records(String batchId) {
		return "/api/v1/animal-batches/" + batchId + "/production-records";
	}

	private static String cancel(String id) {
		return "/api/v1/production-records/" + id + "/cancel";
	}

	private static void expectRefused(RestTestClient.ResponseSpec response, int status, String code) {
		response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
	}

	private static Map<String, Object> record(String type, Object... fields) {
		var record = new HashMap<String, Object>();
		record.put("type", type);
		record.put("producedOn", TODAY.toString());
		for (var i = 0; i < fields.length; i += 2) {
			record.put((String) fields[i], fields[i + 1]);
		}
		return record;
	}
}
