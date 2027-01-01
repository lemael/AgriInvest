package com.agriinvest.investment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import com.agriinvest.IntegrationTest;
import com.agriinvest.TestBrowser;
import com.agriinvest.project.TestCompany;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Le projet de test recherche 1 000 000 FCFA, avec 50 000 FCFA au minimum par investisseur. */
@IntegrationTest
class InvestmentRequestIT {

	private static final String MY_REQUESTS = "/api/v1/investors/me/investment-requests";

	private int port;
	private TestBrowser investor;
	private TestCompany company;
	private String project;

	@BeforeEach
	void publishAProject(@LocalServerPort int port) {
		this.port = port;
		investor = investorWithProfile();
		company = TestCompany.createVerified(port);
		project = company.publish("Poulailler", 1_000_000);
	}

	@Test
	void asksToInvestInAProject() {
		var created = body(request(investor, 200_000).expectStatus().isCreated());

		assertThat(created).containsOnlyKeys("id", "amount", "currency", "status", "createdAt", "cancelledAt", "decidedAt",
				"rejectionReason", "unpaidAt", "disbursements", "project")
				.containsEntry("unpaidAt", null).containsEntry("disbursements", Map.of("confirmed", 0, "unconfirmed", 0))
				.containsEntry("amount", 200_000).containsEntry("currency", "XAF").containsEntry("status", "PENDING")
				.containsEntry("cancelledAt", null).containsEntry("decidedAt", null).containsEntry("rejectionReason", null)
				.containsEntry("project", Map.of("id", project, "title", "Poulailler", "available", true));
		assertThat(created.get("createdAt")).isNotNull();
		investor.get(MY_REQUESTS).expectStatus().isOk().expectBody()
				.jsonPath("$.totalItems").isEqualTo(1)
				.jsonPath("$.items[0].id").isEqualTo(created.get("id"))
				.jsonPath("$.items[0].project.title").isEqualTo("Poulailler");
	}

	/** Le profil n'est demandé qu'à ce moment (ADR-0013). */
	@Test
	void requiresAnInvestorProfile() {
		var withoutProfile = new TestBrowser(port).signUpAs("INVESTOR");

		expectRefused(request(withoutProfile, 200_000), 404, "investor-not-found");
		expectRefused(withoutProfile.get(MY_REQUESTS), 404, "investor-not-found");
	}

	@Test
	void theAmountStaysBetweenTheMinimumAndTheFundingNeed() {
		expectRefused(request(investor, 49_999), 422, "amount-below-minimum");
		expectRefused(request(investor, 1_000_001), 422, "amount-above-need");

		request(investor, 50_000).expectStatus().isCreated();
		request(investorWithProfile(), 1_000_000).expectStatus().isCreated();
	}

	static Stream<Object> invalidAmounts() {
		return Stream.of("", 0, -50_000, 100_000.5, 1e16);
	}

	@ParameterizedTest
	@MethodSource("invalidAmounts")
	void namesAnInvalidAmount(Object amount) {
		investor.post(requests(project), Map.of("amount", amount)).expectStatus().isBadRequest().expectBody()
				.jsonPath("$.code").isEqualTo("validation-failed")
				.jsonPath("$.errors.length()").isEqualTo(1)
				.jsonPath("$.errors[0].field").isEqualTo("amount");
	}

	@Test
	void onlyOneRequestIsPendingPerProject() {
		var first = id(request(investor, 200_000));
		expectRefused(request(investor, 300_000), 409, "investment-request-already-pending");
		// Un autre projet et un autre investisseur ne sont pas concernés.
		var otherProject = company.publish("Étable", 1_000_000);
		investor.post(requests(otherProject), Map.of("amount", 200_000)).expectStatus().isCreated();
		request(investorWithProfile(), 200_000).expectStatus().isCreated();

		cancel(investor, first).expectStatus().isOk();

		request(investor, 300_000).expectStatus().isCreated();
	}

	@Test
	void simultaneousRequestsKeepOnlyOne() throws Exception {
		Callable<Integer> request = () -> request(investor, 200_000).returnResult(String.class).getStatus().value();

		try (var executor = Executors.newFixedThreadPool(4)) {
			var statuses = executor.invokeAll(List.of(request, request, request, request)).stream()
					.map(future -> future.resultNow()).toList();

			assertThat(statuses).containsExactlyInAnyOrder(201, 409, 409, 409);
		}
		investor.get(MY_REQUESTS).expectBody().jsonPath("$.totalItems").isEqualTo(1);
	}

	/** Les demandes en attente ne réservent rien : leur total peut dépasser le montant recherché. */
	@Test
	void pendingRequestsDoNotReserveTheAmount() {
		request(investor, 1_000_000).expectStatus().isCreated();

		request(investorWithProfile(), 1_000_000).expectStatus().isCreated();
	}

	@Test
	void aCancelledRequestStaysInTheListAndCannotBeCancelledAgain() {
		var id = id(request(investor, 200_000));

		cancel(investor, id).expectStatus().isOk().expectBody()
				.jsonPath("$.status").isEqualTo("CANCELLED")
				.jsonPath("$.cancelledAt").isNotEmpty();

		expectRefused(cancel(investor, id), 409, "investment-request-not-pending");
		investor.get(MY_REQUESTS).expectBody()
				.jsonPath("$.items[0].status").isEqualTo("CANCELLED")
				.jsonPath("$.totalItems").isEqualTo(1);
	}

	@Test
	void simultaneousCancellationsSucceedOnlyOnce() throws Exception {
		try (var executor = Executors.newFixedThreadPool(4)) {
			for (var attempt = 0; attempt < 10; attempt++) {
				var id = id(request(investor, 200_000));
				Callable<Integer> cancel = () -> cancel(investor, id).returnResult(String.class).getStatus().value();

				var statuses = executor.invokeAll(List.of(cancel, cancel, cancel, cancel)).stream()
						.map(future -> future.resultNow()).toList();

				assertThat(statuses).containsExactlyInAnyOrder(200, 409, 409, 409);
			}
		}
	}

	@Test
	void listsTheMostRecentRequestsFirstOnePageAtATime() {
		request(investor, 100_000).expectStatus().isCreated();
		for (var title : List.of("Étable", "Porcherie")) {
			var other = company.publish(title, 1_000_000);
			investor.post(requests(other), Map.of("amount", 100_000)).expectStatus().isCreated();
		}

		investor.get(MY_REQUESTS + "?size=2").expectBody()
				.jsonPath("$.items[*].project.title").isEqualTo(List.of("Porcherie", "Étable"))
				.jsonPath("$.totalItems").isEqualTo(3);
		investor.get(MY_REQUESTS + "?size=2&page=1").expectBody()
				.jsonPath("$.items[*].project.title").isEqualTo(List.of("Poulailler"));
	}

	@Test
	void anInvestorNeverReachesTheRequestOfAnother() {
		var id = id(request(investor, 200_000));
		var other = investorWithProfile();

		expectRefused(cancel(other, id), 404, "investment-request-not-found");
		expectRefused(cancel(investor, UUID.randomUUID().toString()), 404, "investment-request-not-found");
		other.get(MY_REQUESTS).expectBody().jsonPath("$.totalItems").isEqualTo(0);
		investor.get(MY_REQUESTS).expectBody().jsonPath("$.items[0].status").isEqualTo("PENDING");
	}

	@Test
	void onlyAProjectOfTheCatalogAcceptsRequests() {
		var draft = company.draft("Brouillon", 1_000_000);

		for (var id : List.of(draft, UUID.randomUUID().toString())) {
			expectRefused(investor.post(requests(id), Map.of("amount", 200_000)), 404, "project-not-found");
		}
		company.decide("reject");
		expectRefused(request(investor, 200_000), 404, "project-not-found");
	}

	/** La demande reste lisible et annulable, et la liste signale que le projet n'est plus disponible. */
	@Test
	void aRequestSurvivesTheWithdrawalOfItsProject() {
		var id = id(request(investor, 200_000));
		company.browser().post("/api/v1/companies/me/projects/" + project + "/withdraw").expectStatus().isOk();

		investor.get(MY_REQUESTS).expectStatus().isOk().expectBody()
				.jsonPath("$.items[0].status").isEqualTo("PENDING")
				.jsonPath("$.items[0].project.title").isEqualTo("Poulailler")
				.jsonPath("$.items[0].project.available").isEqualTo(false);
		cancel(investor, id).expectStatus().isOk();
		expectRefused(request(investor, 200_000), 404, "project-not-found");
	}

	@Test
	void theProjectOfAnUnverifiedCompanyIsNotAvailable() {
		request(investor, 200_000).expectStatus().isCreated();

		company.decide("reject");

		investor.get(MY_REQUESTS).expectBody().jsonPath("$.items[0].project.available").isEqualTo(false);
	}

	@Test
	void onlyInvestorsHaveAccess() {
		var id = id(request(investor, 200_000));

		for (var browser : List.of(company.browser(), company.admin())) {
			expectNoAccess(browser, id, 403, "access-denied");
		}
		expectNoAccess(new TestBrowser(port), id, 401, "not-authenticated");
	}

	@ParameterizedTest
	@ValueSource(strings = {"page=-1", "page=10001", "size=0", "size=101"})
	void refusesAnInvalidPage(String parameter) {
		investor.get(MY_REQUESTS + "?" + parameter).expectStatus().isBadRequest();
	}

	private void expectNoAccess(TestBrowser browser, String requestId, int status, String code) {
		expectRefused(request(browser, 200_000), status, code);
		expectRefused(browser.get(MY_REQUESTS), status, code);
		expectRefused(cancel(browser, requestId), status, code);
	}

	private TestBrowser investorWithProfile() {
		var browser = new TestBrowser(port).signUpAs("INVESTOR");
		browser.post("/api/v1/investors", Map.of("type", "ORGANIZATION", "name", "Fonds Exemple",
				"phone", "+237690000000", "city", "Douala", "country", "CM")).expectStatus().isCreated();
		return browser;
	}

	private RestTestClient.ResponseSpec request(TestBrowser browser, long amount) {
		return browser.post(requests(project), Map.of("amount", amount));
	}

	private static RestTestClient.ResponseSpec cancel(TestBrowser browser, String requestId) {
		return browser.post("/api/v1/investment-requests/" + requestId + "/cancel");
	}

	private static String requests(String projectId) {
		return "/api/v1/projects/" + projectId + "/investment-requests";
	}

	private static String id(RestTestClient.ResponseSpec created) {
		return (String) body(created.expectStatus().isCreated()).get("id");
	}

	private static void expectRefused(RestTestClient.ResponseSpec response, int status, String code) {
		response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> body(RestTestClient.ResponseSpec response) {
		return response.expectBody(Map.class).returnResult().getResponseBody();
	}
}
