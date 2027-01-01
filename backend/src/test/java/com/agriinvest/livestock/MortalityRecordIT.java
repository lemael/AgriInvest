package com.agriinvest.livestock;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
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
class MortalityRecordIT {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Africa/Douala"));
	private static final LocalDate ARRIVAL = TODAY.minusDays(20);

	private int port;
	private TestBrowser company;
	private String batch;
	private String records;

	@BeforeEach
	void createABatchOf100Chickens(@LocalServerPort int port) {
		this.port = port;
		company = LivestockTestData.companyWithProfile(port);
		var farmId = LivestockTestData.createFarm(company, "CHICKEN");
		batch = "/api/v1/animal-batches/"
				+ LivestockTestData.id(company.post("/api/v1/livestock-farms/" + farmId + "/animal-batches", batch(100)));
		records = batch + "/mortality-records";
	}

	@Test
	void aDeclarationReducesTheCurrentCount() {
		company.post(records, deaths(15)).expectStatus().isCreated().expectBody()
				.jsonPath("$.id").isNotEmpty()
				.jsonPath("$.occurredOn").isEqualTo(TODAY.toString())
				.jsonPath("$.deathCount").isEqualTo(15)
				.jsonPath("$.presumedCause").isEqualTo("Maladie")
				.jsonPath("$.confirmedCause").isEmpty()
				// 15 morts x 500 FCFA
				.jsonPath("$.estimatedLoss").isEqualTo(7500)
				.jsonPath("$.currency").isEqualTo("XAF")
				.jsonPath("$.cancelledAt").isEmpty();
		declare(5);

		expectBatch(80, "GROWING");
	}

	@Test
	void theLossIsUnknownWithoutAPurchasePrice() {
		var withoutPrice = batch(100);
		withoutPrice.remove("unitPurchasePrice");
		company.put(batch, withoutPrice).expectStatus().isOk();

		company.post(records, deaths(15)).expectStatus().isCreated().expectBody().jsonPath("$.estimatedLoss").isEmpty();
	}

	@Test
	void aBatchWithoutAnySurvivorIsDead() {
		declare(100);

		expectBatch(0, "DEAD");
	}

	@Test
	void refusesMoreDeathsThanLivingAnimals() {
		declare(90);

		expectRefused(company.post(records, deaths(11)), 422, "not-enough-animals");

		expectBatch(10, "GROWING");
	}

	@Test
	void simultaneousDeclarationsNeverExceedTheLivingAnimals() throws Exception {
		Callable<Integer> declaration = () -> company.post(records, deaths(60)).returnResult(String.class)
				.getStatus().value();

		try (var executor = Executors.newFixedThreadPool(4)) {
			var statuses = executor.invokeAll(List.of(declaration, declaration, declaration, declaration)).stream()
					.map(future -> future.resultNow()).toList();

			assertThat(statuses).containsExactlyInAnyOrder(201, 422, 422, 422);
		}
		expectBatch(40, "GROWING");
	}

	@Test
	void aCancelledDeclarationStaysVisibleButNoLongerCounts() {
		var id = declare(100);

		company.post("/api/v1/mortality-records/" + id + "/cancel").expectStatus().isOk().expectBody()
				.jsonPath("$.cancelledAt").isNotEmpty();

		expectBatch(100, "GROWING");
		company.get(records).expectBody()
				.jsonPath("$.items[0].id").isEqualTo(id)
				.jsonPath("$.items[0].deathCount").isEqualTo(100)
				.jsonPath("$.items[0].cancelledAt").isNotEmpty();
		expectRefused(company.post("/api/v1/mortality-records/" + id + "/cancel"), 409, "mortality-record-cancelled");
		expectRefused(confirmCause(company, id, "Newcastle"), 409, "mortality-record-cancelled");
	}

	@Test
	void theCauseCanBeConfirmedLater() {
		var id = declare(15);

		confirmCause(company, id, "  Newcastle  ").expectStatus().isOk().expectBody()
				.jsonPath("$.presumedCause").isEqualTo("Maladie")
				.jsonPath("$.confirmedCause").isEqualTo("Newcastle");
		confirmCause(company, id, " ").expectStatus().isBadRequest();
	}

	@Test
	void deathsCannotPrecedeTheArrival() {
		var tooEarly = deaths(1);
		tooEarly.put("occurredOn", ARRIVAL.minusDays(1).toString());
		expectRefused(company.post(records, tooEarly), 422, "death-before-arrival");

		var onArrival = deaths(1);
		onArrival.put("occurredOn", ARRIVAL.toString());
		company.post(records, onArrival).expectStatus().isCreated();
	}

	@Test
	void theBatchStaysConsistentWithItsDeclarations() {
		var id = declare(30);
		var laterArrival = batch(100);
		laterArrival.put("arrivedOn", TODAY.toString());
		var earlierDeath = deaths(1);
		earlierDeath.put("occurredOn", ARRIVAL.plusDays(1).toString());
		var earlierId = LivestockTestData.id(company.post(records, earlierDeath));

		expectRefused(company.put(batch, batch(30)), 422, "initial-count-too-low");
		expectRefused(company.put(batch, laterArrival), 422, "death-before-arrival");
		company.put(batch, batch(31)).expectStatus().isOk();
		expectBatch(0, "DEAD");

		// Une déclaration annulée ne bloque plus rien.
		company.post("/api/v1/mortality-records/" + id + "/cancel").expectStatus().isOk();
		company.post("/api/v1/mortality-records/" + earlierId + "/cancel").expectStatus().isOk();
		company.put(batch, laterArrival).expectStatus().isOk();
	}

	@Test
	void listsDeclarationsFromTheMostRecent() {
		for (var daysAgo : List.of(3, 1, 2)) {
			var declaration = deaths(daysAgo);
			declaration.put("occurredOn", TODAY.minusDays(daysAgo).toString());
			company.post(records, declaration).expectStatus().isCreated();
		}

		company.get(records + "?size=2").expectStatus().isOk().expectBody()
				.jsonPath("$.items[*].deathCount").isEqualTo(List.of(1, 2))
				.jsonPath("$.totalItems").isEqualTo(3);
		company.get(records + "?size=0").expectStatus().isBadRequest();
	}

	@Test
	void theDeclarationsOfAnotherCompanyLookLikeUnknownOnes() {
		var id = declare(15);
		var other = LivestockTestData.companyWithProfile(port);

		expectRefused(other.get(records), 404, "animal-batch-not-found");
		expectRefused(other.post(records, deaths(1)), 404, "animal-batch-not-found");
		for (var record : List.of(id, UUID.randomUUID().toString())) {
			expectRefused(other.post("/api/v1/mortality-records/" + record + "/cancel"), 404, "mortality-record-not-found");
			expectRefused(confirmCause(other, record, "Autre"), 404, "mortality-record-not-found");
		}
		expectBatch(85, "GROWING");
	}

	@Test
	void onlyCompaniesHaveAccess() {
		var id = declare(15);

		for (var browser : List.of(new TestBrowser(port).signUpAs("INVESTOR"), new TestBrowser(port).loginAsAdmin())) {
			expectRefused(browser.get(records), 403, "access-denied");
			expectRefused(browser.post(records, deaths(1)), 403, "access-denied");
			expectRefused(browser.post("/api/v1/mortality-records/" + id + "/cancel"), 403, "access-denied");
			expectRefused(confirmCause(browser, id, "Autre"), 403, "access-denied");
		}
		expectRefused(new TestBrowser(port).get(records), 401, "not-authenticated");
	}

	static Stream<Arguments> invalidValues() {
		return Stream.of(
				Arguments.of("occurredOn", null),
				Arguments.of("occurredOn", TODAY.plusDays(1).toString()),
				Arguments.of("deathCount", null),
				Arguments.of("deathCount", 0),
				Arguments.of("presumedCause", "a".repeat(501)),
				Arguments.of("confirmedCause", "a".repeat(501)));
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void namesTheInvalidField(String field, Object value) {
		var declaration = deaths(1);
		declaration.put(field, value);

		company.post(records, declaration).expectStatus().isBadRequest().expectBody()
				.jsonPath("$.code").isEqualTo("validation-failed")
				.jsonPath("$.errors.length()").isEqualTo(1)
				.jsonPath("$.errors[0].field").isEqualTo(field);
	}

	private String declare(int deathCount) {
		return LivestockTestData.id(company.post(records, deaths(deathCount)));
	}

	private void expectBatch(int currentCount, String status) {
		company.get(batch).expectStatus().isOk().expectBody()
				.jsonPath("$.currentCount").isEqualTo(currentCount)
				.jsonPath("$.status").isEqualTo(status);
	}

	private static RestTestClient.ResponseSpec confirmCause(TestBrowser browser, String id, String cause) {
		return browser.put("/api/v1/mortality-records/" + id + "/confirmed-cause", Map.of("confirmedCause", cause));
	}

	private static void expectRefused(RestTestClient.ResponseSpec response, int status, String code) {
		response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
	}

	private static Map<String, Object> batch(int initialCount) {
		var batch = LivestockTestData.batch("LOT-001", initialCount, ARRIVAL);
		batch.put("unitPurchasePrice", 500);
		return batch;
	}

	private static Map<String, Object> deaths(int count) {
		var declaration = new HashMap<String, Object>();
		declaration.put("occurredOn", TODAY.toString());
		declaration.put("deathCount", count);
		declaration.put("presumedCause", "Maladie");
		return declaration;
	}
}
