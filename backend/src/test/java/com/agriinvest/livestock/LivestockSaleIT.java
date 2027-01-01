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
class LivestockSaleIT {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Africa/Douala"));
	private static final LocalDate ARRIVAL = TODAY.minusDays(20);

	private int port;
	private TestBrowser company;
	private String farmId;
	private String batchId;
	private String sales;

	@BeforeEach
	void createABatchOf1000Chickens(@LocalServerPort int port) {
		this.port = port;
		company = LivestockTestData.companyWithProfile(port);
		farmId = LivestockTestData.createFarm(company, "CHICKEN");
		batchId = createBatch(farmId);
		sales = sales(farmId);
	}

	@Test
	void sellingAnimalsReducesTheBatch() {
		var sale = animals(500);
		sale.put("customer", "  Marché central  ");

		company.post(sales, sale).expectStatus().isCreated().expectBody()
				.jsonPath("$.id").isNotEmpty()
				.jsonPath("$.farmId").isEqualTo(farmId)
				.jsonPath("$.batchId").isEqualTo(batchId)
				.jsonPath("$.product").isEqualTo("ANIMALS")
				.jsonPath("$.soldOn").isEqualTo(TODAY.toString())
				.jsonPath("$.quantity").isEqualTo(500)
				.jsonPath("$.unitPrice").isEqualTo(4000)
				.jsonPath("$.revenue").isEqualTo(2_000_000)
				.jsonPath("$.currency").isEqualTo("XAF")
				.jsonPath("$.customer").isEqualTo("Marché central")
				.jsonPath("$.cancelledAt").isEmpty();

		expectBatch(500, "GROWING");
	}

	@Test
	void sellingProductsKeepsTheAnimals() {
		company.post(sales, product("EGGS", 300)).expectStatus().isCreated().expectBody()
				.jsonPath("$.batchId").isEmpty()
				.jsonPath("$.revenue").isEqualTo(30_000);

		expectBatch(1000, "GROWING");
	}

	@Test
	void theRevenueIsRoundedToTheFranc() {
		var dairyFarm = LivestockTestData.createFarm(company, "GOAT");
		var sale = product("MILK", 2.25);
		sale.put("unitPrice", 333);

		// 2,25 x 333 = 749,25
		company.post(sales(dairyFarm), sale).expectStatus().isCreated().expectBody()
				.jsonPath("$.revenue").isEqualTo(749);
	}

	@Test
	void deathsAndSalesShareTheSameAnimals() {
		company.post(deaths(), Map.of("occurredOn", TODAY.toString(), "deathCount", 100)).expectStatus().isCreated();

		expectRefused(company.post(sales, animals(901)), 422, "not-enough-animals");
		company.post(sales, animals(900)).expectStatus().isCreated();

		expectBatch(0, "SOLD");
		expectRefused(company.post(deaths(), Map.of("occurredOn", TODAY.toString(), "deathCount", 1)), 422,
				"not-enough-animals");
		company.get("/api/v1/livestock-farms/" + farmId + "/animal-batches").expectBody()
				.jsonPath("$.items[0].currentCount").isEqualTo(0)
				.jsonPath("$.items[0].status").isEqualTo("SOLD");
	}

	@Test
	void simultaneousSalesNeverExceedTheLivingAnimals() throws Exception {
		Callable<Integer> sale = () -> company.post(sales, animals(600)).returnResult(String.class).getStatus().value();

		try (var executor = Executors.newFixedThreadPool(4)) {
			var statuses = executor.invokeAll(List.of(sale, sale, sale, sale)).stream()
					.map(future -> future.resultNow()).toList();

			assertThat(statuses).containsExactlyInAnyOrder(201, 422, 422, 422);
		}
		expectBatch(400, "GROWING");
	}

	@Test
	void aCancelledSaleStaysVisibleAndReturnsTheAnimals() {
		var id = LivestockTestData.id(company.post(sales, animals(1000)));

		company.post(cancel(id)).expectStatus().isOk().expectBody().jsonPath("$.cancelledAt").isNotEmpty();

		expectBatch(1000, "GROWING");
		company.get(sales).expectBody()
				.jsonPath("$.items[0].id").isEqualTo(id)
				.jsonPath("$.items[0].cancelledAt").isNotEmpty();
		expectRefused(company.post(cancel(id)), 409, "livestock-sale-cancelled");
	}

	@Test
	void theBatchStaysConsistentWithItsSales() {
		var sale = animals(300);
		sale.put("soldOn", ARRIVAL.plusDays(1).toString());
		company.post(sales, sale).expectStatus().isCreated();
		var uri = "/api/v1/animal-batches/" + batchId;

		expectRefused(company.put(uri, LivestockTestData.batch("LOT-001", 299, ARRIVAL)), 422, "initial-count-too-low");
		expectRefused(company.put(uri, LivestockTestData.batch("LOT-001", 1000, TODAY)), 422, "date-before-arrival");
		company.put(uri, LivestockTestData.batch("LOT-001", 300, ARRIVAL)).expectStatus().isOk();
		expectBatch(0, "SOLD");
	}

	@Test
	void refusesInconsistentSales() {
		var withoutBatch = animals(1);
		withoutBatch.remove("batchId");
		var halfAnimal = animals(1);
		halfAnimal.put("quantity", 1.5);
		var eggsFromABatch = product("EGGS", 10);
		eggsFromABatch.put("batchId", batchId);
		var tooEarly = animals(1);
		tooEarly.put("soldOn", ARRIVAL.minusDays(1).toString());

		expectRefused(company.post(sales, withoutBatch), 422, "sale-fields-mismatch");
		expectRefused(company.post(sales, halfAnimal), 422, "sale-fields-mismatch");
		expectRefused(company.post(sales, product("EGGS", 1.5)), 422, "sale-fields-mismatch");
		expectRefused(company.post(sales, eggsFromABatch), 422, "sale-fields-mismatch");
		expectRefused(company.post(sales, product("MILK", 10)), 422, "product-species-mismatch");
		expectRefused(company.post(sales, tooEarly), 422, "date-before-arrival");
	}

	@Test
	void theBatchMustBelongToTheFarm() {
		var otherFarm = LivestockTestData.createFarm(company, "CHICKEN");

		expectRefused(company.post(sales(otherFarm), animals(1)), 404, "animal-batch-not-found");

		expectBatch(1000, "GROWING");
	}

	static Stream<Arguments> invalidValues() {
		return Stream.of(
				Arguments.of("product", null),
				Arguments.of("soldOn", null),
				Arguments.of("soldOn", TODAY.plusDays(1).toString()),
				Arguments.of("quantity", null),
				Arguments.of("quantity", 0),
				Arguments.of("quantity", 1.234),
				Arguments.of("unitPrice", null),
				Arguments.of("unitPrice", 0),
				Arguments.of("unitPrice", 99.5),
				Arguments.of("customer", "a".repeat(201)));
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void namesTheInvalidField(String field, Object value) {
		var sale = product("EGGS", 10);
		sale.put(field, value);

		company.post(sales, sale).expectStatus().isBadRequest().expectBody()
				.jsonPath("$.code").isEqualTo("validation-failed")
				.jsonPath("$.errors.length()").isEqualTo(1)
				.jsonPath("$.errors[0].field").isEqualTo(field);
	}

	@Test
	void listsTheSalesOfTheFarmFromTheMostRecent() {
		for (var daysAgo : List.of(3, 1, 2)) {
			var sale = product("EGGS", daysAgo);
			sale.put("soldOn", TODAY.minusDays(daysAgo).toString());
			company.post(sales, sale).expectStatus().isCreated();
		}
		var otherFarm = LivestockTestData.createFarm(company, "CHICKEN");
		company.post(sales(otherFarm), product("EGGS", 99)).expectStatus().isCreated();

		company.get(sales + "?size=2").expectStatus().isOk().expectBody()
				.jsonPath("$.items[0].quantity").isEqualTo(1)
				.jsonPath("$.items[1].quantity").isEqualTo(2)
				.jsonPath("$.items.length()").isEqualTo(2)
				.jsonPath("$.totalItems").isEqualTo(3);
		company.get(sales + "?size=0").expectStatus().isBadRequest();
	}

	@Test
	void onlyTheOwnerHasAccess() {
		var id = LivestockTestData.id(company.post(sales, animals(1)));
		var other = LivestockTestData.companyWithProfile(port);
		var otherFarm = LivestockTestData.createFarm(other, "CHICKEN");

		expectRefused(other.get(sales), 404, "livestock-farm-not-found");
		expectRefused(other.post(sales, animals(1)), 404, "livestock-farm-not-found");
		// Le lot d'une autre entreprise, vendu depuis son propre élevage.
		expectRefused(other.post(sales(otherFarm), animals(1)), 404, "animal-batch-not-found");
		expectRefused(other.post(cancel(id)), 404, "livestock-sale-not-found");
		expectRefused(other.post(cancel(UUID.randomUUID().toString())), 404, "livestock-sale-not-found");
		for (var browser : List.of(new TestBrowser(port).signUpAs("INVESTOR"), new TestBrowser(port).loginAsAdmin())) {
			expectRefused(browser.get(sales), 403, "access-denied");
			expectRefused(browser.post(sales, animals(1)), 403, "access-denied");
			expectRefused(browser.post(cancel(id)), 403, "access-denied");
		}
		expectRefused(new TestBrowser(port).get(sales), 401, "not-authenticated");
		expectBatch(999, "GROWING");
	}

	private String createBatch(String farm) {
		return LivestockTestData.id(company.post("/api/v1/livestock-farms/" + farm + "/animal-batches",
				LivestockTestData.batch("LOT-001", 1000, ARRIVAL)));
	}

	private void expectBatch(int currentCount, String status) {
		company.get("/api/v1/animal-batches/" + batchId).expectStatus().isOk().expectBody()
				.jsonPath("$.currentCount").isEqualTo(currentCount)
				.jsonPath("$.status").isEqualTo(status);
	}

	private String deaths() {
		return "/api/v1/animal-batches/" + batchId + "/mortality-records";
	}

	private static String sales(String farm) {
		return "/api/v1/livestock-farms/" + farm + "/livestock-sales";
	}

	private static String cancel(String id) {
		return "/api/v1/livestock-sales/" + id + "/cancel";
	}

	private static void expectRefused(RestTestClient.ResponseSpec response, int status, String code) {
		response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
	}

	private Map<String, Object> animals(int quantity) {
		var sale = sale("ANIMALS", quantity, 4000);
		sale.put("batchId", batchId);
		return sale;
	}

	private static Map<String, Object> product(String product, Object quantity) {
		return sale(product, quantity, 100);
	}

	private static Map<String, Object> sale(String product, Object quantity, int unitPrice) {
		var sale = new HashMap<String, Object>();
		sale.put("product", product);
		sale.put("soldOn", TODAY.toString());
		sale.put("quantity", quantity);
		sale.put("unitPrice", unitPrice);
		return sale;
	}
}
