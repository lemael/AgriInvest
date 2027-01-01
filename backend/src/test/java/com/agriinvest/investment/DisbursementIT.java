package com.agriinvest.investment;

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
import com.agriinvest.project.TestCompany;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.client.RestTestClient;

/** L'entreprise a accepté une demande de 600 000 FCFA, sur un projet de 1 000 000 FCFA. */
@IntegrationTest
class DisbursementIT {

	private static final String TODAY = LocalDate.now(ZoneId.of("Africa/Douala")).toString();
	private static final String MY_REQUESTS = "/api/v1/investors/me/investment-requests";

	private int port;
	private TestCompany company;
	private TestBrowser investor;
	private String project;
	private String request;

	@BeforeEach
	void acceptARequest(@LocalServerPort int port) {
		this.port = port;
		company = TestCompany.createVerified(port);
		project = company.publish("Poulailler", 1_000_000);
		investor = investorWithProfile();
		request = ask(investor, 600_000);
		company.browser().post(received(request) + "/accept").expectStatus().isOk();
	}

	@Test
	void theCompanyDeclaresAPaymentThatTheInvestorConfirms() {
		var declared = body(declare(200_000).expectStatus().isCreated());

		assertThat(declared).containsOnlyKeys("id", "amount", "currency", "receivedOn", "status", "declaredAt",
				"answeredAt", "disputeReason").containsEntry("amount", 200_000).containsEntry("currency", "XAF")
				.containsEntry("receivedOn", TODAY).containsEntry("status", "DECLARED")
				.containsEntry("answeredAt", null).containsEntry("disputeReason", null);
		expectTotals(0, 200_000);

		answer(declared.get("id"), "confirm").expectStatus().isOk().expectBody()
				.jsonPath("$.status").isEqualTo("CONFIRMED")
				.jsonPath("$.answeredAt").isNotEmpty();

		expectTotals(200_000, 0);
		for (var history : List.of(company.browser().get(received(request) + "/disbursements"),
				investor.get(sent(request) + "/disbursements"))) {
			history.expectStatus().isOk().expectBody()
					.jsonPath("$.totalItems").isEqualTo(1)
					.jsonPath("$.items[0].id").isEqualTo(declared.get("id"))
					.jsonPath("$.items[0].status").isEqualTo("CONFIRMED");
		}
	}

	@Test
	void severalPaymentsNeverExceedTheAcceptedAmount() {
		declare(400_000).expectStatus().isCreated();
		expectRefused(declare(200_001), 422, "amount-above-accepted");

		declare(200_000).expectStatus().isCreated();

		expectRefused(declare(1), 422, "amount-above-accepted");
		expectTotals(0, 600_000);
	}

	@Test
	void simultaneousPaymentsNeverExceedTheAcceptedAmount() throws Exception {
		Callable<Integer> declaration = () -> status(declare(300_000));

		assertThat(simultaneously(List.of(declaration, declaration, declaration, declaration)))
				.containsExactlyInAnyOrder(201, 201, 422, 422);
		expectTotals(0, 600_000);
	}

	/** L'entreprise corrige une erreur en annulant puis en déclarant à nouveau. */
	@Test
	void aDisputedPaymentCanBeCancelledThenDeclaredAgain() {
		var id = id(declare(600_000));

		dispute(id, "  J'ai versé 500 000  ").expectStatus().isOk().expectBody()
				.jsonPath("$.status").isEqualTo("DISPUTED")
				.jsonPath("$.disputeReason").isEqualTo("J'ai versé 500 000")
				.jsonPath("$.answeredAt").isNotEmpty();
		expectTotals(0, 600_000);

		cancel(id).expectStatus().isOk().expectBody().jsonPath("$.status").isEqualTo("CANCELLED");
		expectTotals(0, 0);
		declare(500_000).expectStatus().isCreated();
		investor.get(sent(request) + "/disbursements").expectBody()
				.jsonPath("$.items[*].status").isEqualTo(List.of("DECLARED", "CANCELLED"));
	}

	@Test
	void theInvestorMayConfirmAPaymentAfterDisputingIt() {
		var id = id(declare(200_000));
		dispute(id, "Je ne le retrouve pas").expectStatus().isOk();

		answer(id, "confirm").expectStatus().isOk().expectBody()
				.jsonPath("$.status").isEqualTo("CONFIRMED")
				.jsonPath("$.disputeReason").isEmpty();
		expectTotals(200_000, 0);
	}

	@Test
	void aConfirmedOrCancelledPaymentIsFinal() {
		var confirmed = id(declare(200_000));
		answer(confirmed, "confirm").expectStatus().isOk();
		var cancelled = id(declare(200_000));
		cancel(cancelled).expectStatus().isOk();

		for (var id : List.of(confirmed, cancelled)) {
			expectRefused(answer(id, "confirm"), 409, "disbursement-closed");
			expectRefused(dispute(id, "Motif"), 409, "disbursement-closed");
			expectRefused(cancel(id), 409, "disbursement-closed");
		}
	}

	@Test
	void simultaneousConfirmationAndCancellationKeepOnlyOne() throws Exception {
		for (var attempt = 0; attempt < 10; attempt++) {
			var id = id(declare(1_000));

			assertThat(simultaneously(List.of(() -> status(answer(id, "confirm")), () -> status(cancel(id)))))
					.containsExactlyInAnyOrder(200, 409);
		}
	}

	@Test
	void anUnpaidRequestGivesItsAmountBackToTheProject() {
		expectRemaining(400_000);

		var unpaid = body(markUnpaid(request).expectStatus().isOk());

		assertThat(unpaid).containsEntry("status", "UNPAID");
		assertThat(unpaid.get("unpaidAt")).isNotNull();
		// Sans accord, l'entreprise ne voit plus les coordonnées.
		assertThat((Map<?, ?>) unpaid.get("investor")).extracting("phone", "email").containsOnlyNulls();
		expectRemaining(1_000_000);
		investor.get(MY_REQUESTS).expectBody()
				.jsonPath("$.items[0].status").isEqualTo("UNPAID")
				.jsonPath("$.items[0].unpaidAt").isNotEmpty();
		expectRefused(markUnpaid(request), 409, "investment-request-not-accepted");
		expectRefused(declare(1_000), 409, "investment-request-not-accepted");
		ask(investor, 1_000_000);
	}

	@Test
	void aRequestWithAPaymentIsNotUnpaid() {
		var id = id(declare(1_000));
		expectRefused(markUnpaid(request), 409, "disbursement-exists");
		dispute(id, "Motif").expectStatus().isOk();
		expectRefused(markUnpaid(request), 409, "disbursement-exists");

		cancel(id).expectStatus().isOk();

		markUnpaid(request).expectStatus().isOk();
	}

	@Test
	void simultaneousPaymentAndUnpaidMarkKeepOnlyOne() throws Exception {
		for (var attempt = 0; attempt < 10; attempt++) {
			var other = ask(investor, 50_000);
			company.browser().post(received(other) + "/accept").expectStatus().isOk();

			var statuses = simultaneously(List.of(
					() -> status(declare(other, 1_000)),
					() -> status(markUnpaid(other))));

			assertThat(statuses).isIn(List.of(201, 409), List.of(409, 200));
			if (statuses.getFirst() == 201) {
				var id = ((Map<?, ?>) ((List<?>) body(company.browser().get(received(other) + "/disbursements"))
						.get("items")).getFirst()).get("id");
				company.browser().post(received(other) + "/disbursements/" + id + "/cancel").expectStatus().isOk();
				markUnpaid(other).expectStatus().isOk();
			}
			expectRemaining(400_000);
		}
	}

	@Test
	void onlyAnAcceptedRequestReceivesPayments() {
		var pending = ask(investorWithProfile(), 100_000);

		expectRefused(declare(pending, 1_000), 409, "investment-request-not-accepted");
		expectRefused(markUnpaid(pending), 409, "investment-request-not-accepted");
	}

	/** L'argent prêté doit rester suivi, quoi qu'il arrive au projet. */
	@Test
	void paymentsContinueAfterTheWithdrawalAndTheLossOfVerification() {
		company.browser().post("/api/v1/companies/me/projects/" + project + "/withdraw").expectStatus().isOk();
		company.decide("reject");

		var id = id(declare(200_000));
		answer(id, "confirm").expectStatus().isOk();

		expectTotals(200_000, 0);
	}

	static Stream<Arguments> invalidValues() {
		var tomorrow = LocalDate.parse(TODAY).plusDays(1).toString();
		return Stream.of(Arguments.of("amount", null), Arguments.of("amount", 0), Arguments.of("amount", -1),
				Arguments.of("amount", 1.5), Arguments.of("receivedOn", null), Arguments.of("receivedOn", tomorrow));
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void namesTheInvalidField(String field, Object value) {
		var payment = payment(1_000);
		payment.put(field, value);

		company.browser().post(received(request) + "/disbursements", payment).expectStatus().isBadRequest().expectBody()
				.jsonPath("$.code").isEqualTo("validation-failed")
				.jsonPath("$.errors.length()").isEqualTo(1)
				.jsonPath("$.errors[0].field").isEqualTo(field);
	}

	@Test
	void aPaymentNeverPrecedesTheAcceptance() {
		var payment = payment(1_000);
		payment.put("receivedOn", LocalDate.parse(TODAY).minusDays(1).toString());

		expectRefused(company.browser().post(received(request) + "/disbursements", payment), 422,
				"date-before-acceptance");
	}

	@Test
	void aDisputeNeedsAReason() {
		var id = id(declare(1_000));

		for (var reason : List.of(" ", "a".repeat(1001))) {
			dispute(id, reason).expectStatus().isBadRequest().expectBody()
					.jsonPath("$.errors[0].field").isEqualTo("reason");
		}
	}

	@Test
	void nobodyReachesThePaymentsOfOthers() {
		var id = id(declare(1_000));
		var otherCompany = TestCompany.createVerified(port);
		var otherInvestor = investorWithProfile();
		var otherRequest = ask(otherInvestor, 100_000);

		expectRefused(otherCompany.browser().get(received(request) + "/disbursements"), 404, "project-not-found");
		expectRefused(otherCompany.browser().post(received(request) + "/disbursements", payment(1)), 404,
				"project-not-found");
		expectRefused(otherCompany.browser().post(received(request) + "/disbursements/" + id + "/cancel"), 404,
				"project-not-found");
		expectRefused(otherCompany.browser().post(received(request) + "/mark-unpaid"), 404, "project-not-found");
		for (var path : List.of(sent(request), sent(UUID.randomUUID().toString()))) {
			expectRefused(otherInvestor.get(path + "/disbursements"), 404, "investment-request-not-found");
			expectRefused(otherInvestor.post(path + "/disbursements/" + id + "/confirm"), 404,
					"investment-request-not-found");
			expectRefused(otherInvestor.post(path + "/disbursements/" + id + "/dispute", Map.of("reason", "Motif")), 404,
					"investment-request-not-found");
		}
		// Le versement d'un autre, appelé par sa propre demande.
		expectRefused(otherInvestor.post(sent(otherRequest) + "/disbursements/" + id + "/confirm"), 404,
				"disbursement-not-found");
		expectRefused(company.browser().post(received(otherRequest) + "/disbursements/" + id + "/cancel"), 404,
				"disbursement-not-found");
		expectTotals(0, 1_000);
	}

	@Test
	void eachRoleHasItsOwnActions() {
		var id = id(declare(1_000));
		var anonymous = new TestBrowser(port);

		for (var browser : List.of(investor, company.admin(), anonymous)) {
			var status = browser == anonymous ? 401 : 403;
			var code = browser == anonymous ? "not-authenticated" : "access-denied";
			expectRefused(browser.get(received(request) + "/disbursements"), status, code);
			expectRefused(browser.post(received(request) + "/disbursements", payment(1)), status, code);
			expectRefused(browser.post(received(request) + "/disbursements/" + id + "/cancel"), status, code);
			expectRefused(browser.post(received(request) + "/mark-unpaid"), status, code);
		}
		for (var browser : List.of(company.browser(), company.admin(), anonymous)) {
			var status = browser == anonymous ? 401 : 403;
			var code = browser == anonymous ? "not-authenticated" : "access-denied";
			expectRefused(browser.get(sent(request) + "/disbursements"), status, code);
			expectRefused(browser.post(sent(request) + "/disbursements/" + id + "/confirm"), status, code);
			expectRefused(browser.post(sent(request) + "/disbursements/" + id + "/dispute", Map.of("reason", "Motif")),
					status, code);
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"page=-1", "page=10001", "size=0", "size=101"})
	void refusesAnInvalidPage(String parameter) {
		investor.get(sent(request) + "/disbursements?" + parameter).expectStatus().isBadRequest();
		company.browser().get(received(request) + "/disbursements?" + parameter).expectStatus().isBadRequest();
	}

	/** L'entreprise et l'investisseur voient les mêmes totaux. */
	private void expectTotals(long confirmed, long unconfirmed) {
		for (var requests : List.of(company.browser().get(receivedBy(project) + "?status=ACCEPTED"),
				investor.get(MY_REQUESTS))) {
			requests.expectStatus().isOk().expectBody()
					.jsonPath("$.items[0].disbursements.confirmed").isEqualTo(confirmed)
					.jsonPath("$.items[0].disbursements.unconfirmed").isEqualTo(unconfirmed);
		}
	}

	private void expectRemaining(long amount) {
		company.browser().get("/api/v1/companies/me/projects/" + project).expectBody()
				.jsonPath("$.fundingNeed.remainingAmount").isEqualTo(amount);
	}

	private RestTestClient.ResponseSpec declare(long amount) {
		return declare(request, amount);
	}

	private RestTestClient.ResponseSpec declare(String requestId, long amount) {
		return company.browser().post(received(requestId) + "/disbursements", payment(amount));
	}

	private static Map<String, Object> payment(long amount) {
		return new HashMap<>(Map.of("amount", amount, "receivedOn", TODAY));
	}

	private RestTestClient.ResponseSpec cancel(String id) {
		return company.browser().post(received(request) + "/disbursements/" + id + "/cancel");
	}

	private RestTestClient.ResponseSpec markUnpaid(String requestId) {
		return company.browser().post(received(requestId) + "/mark-unpaid");
	}

	private RestTestClient.ResponseSpec answer(Object id, String answer) {
		return investor.post(sent(request) + "/disbursements/" + id + "/" + answer);
	}

	private RestTestClient.ResponseSpec dispute(String id, String reason) {
		return investor.post(sent(request) + "/disbursements/" + id + "/dispute", Map.of("reason", reason));
	}

	private TestBrowser investorWithProfile() {
		var browser = new TestBrowser(port).signUpAs("INVESTOR");
		browser.post("/api/v1/investors", Map.of("type", "ORGANIZATION", "name", "Fonds Exemple",
				"phone", "+237690000000", "city", "Douala", "country", "CM")).expectStatus().isCreated();
		return browser;
	}

	private String ask(TestBrowser browser, long amount) {
		return id(browser.post("/api/v1/projects/" + project + "/investment-requests", Map.of("amount", amount)));
	}

	private static String receivedBy(String projectId) {
		return "/api/v1/companies/me/projects/" + projectId + "/investment-requests";
	}

	private String received(String requestId) {
		return receivedBy(project) + "/" + requestId;
	}

	private static String sent(String requestId) {
		return "/api/v1/investment-requests/" + requestId;
	}

	private static List<Integer> simultaneously(List<Callable<Integer>> actions) throws InterruptedException {
		try (var executor = Executors.newFixedThreadPool(actions.size())) {
			return executor.invokeAll(actions).stream().map(future -> future.resultNow()).toList();
		}
	}

	private static int status(RestTestClient.ResponseSpec response) {
		return response.returnResult(String.class).getStatus().value();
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
