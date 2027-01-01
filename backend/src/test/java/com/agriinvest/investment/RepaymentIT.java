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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * Projet de 1 000 000 FCFA à 10 % sur 12 mois, remboursé chaque mois. Une demande de 600 000 FCFA est acceptée,
 * et 300 000 FCFA sont versés et confirmés : 330 000 FCFA à rembourser, soit 27 500 FCFA par mois.
 */
@IntegrationTest
class RepaymentIT {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Africa/Douala"));

	@Autowired
	private JdbcTemplate database;

	private int port;
	private TestCompany company;
	private TestBrowser investor;
	private String project;
	private String request;

	@BeforeEach
	void confirmAPayment(@LocalServerPort int port) {
		this.port = port;
		company = TestCompany.createVerified(port);
		project = company.publish("Poulailler", 1_000_000, 12, "MONTHLY");
		investor = investorWithProfile();
		request = accepted(investor, 600_000);
		confirmDisbursement(300_000);
	}

	@Test
	void closingTheDisbursementsStartsTheLoan() {
		var loan = body(close().expectStatus().isCreated());

		assertThat(loan).containsOnlyKeys("principal", "interest", "totalToRepay", "currency", "interestRatePercent",
				"durationMonths", "repaymentMode", "startedOn", "status", "repayments", "remaining", "installments")
				.containsEntry("principal", 300_000).containsEntry("interest", 30_000)
				.containsEntry("totalToRepay", 330_000).containsEntry("currency", "XAF")
				.containsEntry("interestRatePercent", 10).containsEntry("durationMonths", 12)
				.containsEntry("repaymentMode", "MONTHLY").containsEntry("startedOn", TODAY.toString())
				.containsEntry("status", "ONGOING").containsEntry("remaining", 330_000)
				.containsEntry("repayments", Map.of("confirmed", 0, "unconfirmed", 0));
		assertThat((List<?>) loan.get("installments")).hasSize(12).first().isEqualTo(
				Map.of("dueOn", TODAY.plusMonths(1).toString(), "amount", 27_500, "paid", 0, "late", false));
		assertThat(body(investor.get(sent(request) + "/loan").expectStatus().isOk())).isEqualTo(loan);
		assertThat(body(company.browser().get(received(request) + "/loan").expectStatus().isOk())).isEqualTo(loan);
	}

	/** Les 300 000 FCFA jamais versés redeviennent disponibles. */
	@Test
	void closingGivesTheMissingMoneyBackToTheProject() {
		expectRemainingToFund(400_000);

		close().expectStatus().isCreated();

		expectRemainingToFund(700_000);
		investor.get("/api/v1/investors/me/investment-requests").expectBody()
				.jsonPath("$.items[0].status").isEqualTo("LENT")
				.jsonPath("$.items[0].amount").isEqualTo(600_000)
				.jsonPath("$.items[0].disbursements.confirmed").isEqualTo(300_000);
		// L'entreprise garde les coordonnées de son prêteur.
		company.browser().get(receivedBy(project) + "?status=LENT").expectBody()
				.jsonPath("$.items[0].investor.phone").isEqualTo("+237690000000")
				.jsonPath("$.items[0].investor.email").isNotEmpty();
	}

	@Test
	void everyDisbursementMustBeAnsweredBeforeClosing() {
		var open = declareDisbursement(request, 100_000);
		expectRefused(close(), 409, "disbursement-unanswered");
		investor.post(sent(request) + "/disbursements/" + open + "/dispute", Map.of("reason", "Motif"))
				.expectStatus().isOk();
		expectRefused(close(), 409, "disbursement-unanswered");

		company.browser().post(received(request) + "/disbursements/" + open + "/cancel").expectStatus().isOk();

		close().expectStatus().isCreated();
	}

	@Test
	void aLoanNeedsConfirmedMoney() {
		var unpaid = accepted(investorWithProfile(), 100_000);

		expectRefused(company.browser().post(received(unpaid) + "/close-disbursements"), 409,
				"no-confirmed-disbursement");
	}

	@Test
	void closingIsFinal() {
		close().expectStatus().isCreated();

		expectRefused(close(), 409, "investment-request-not-accepted");
		expectRefused(company.browser().post(received(request) + "/disbursements", disbursement(1_000)), 409,
				"investment-request-not-accepted");
		expectRefused(company.browser().post(received(request) + "/mark-unpaid"), 409,
				"investment-request-not-accepted");
	}

	@Test
	void simultaneousClosingsStartOneLoan() throws Exception {
		Callable<Integer> closing = () -> status(close());

		assertThat(simultaneously(List.of(closing, closing, closing, closing)))
				.containsExactlyInAnyOrder(201, 409, 409, 409);
		expectRemainingToFund(700_000);
	}

	@Test
	void nothingIsRepaidBeforeTheLoanStarts() {
		expectRefused(investor.get(sent(request) + "/loan"), 404, "loan-not-found");
		expectRefused(company.browser().get(received(request) + "/loan"), 404, "loan-not-found");
		expectRefused(declare(1_000), 404, "loan-not-found");
	}

	@Test
	void theCompanyDeclaresARepaymentThatTheInvestorConfirms() {
		close().expectStatus().isCreated();

		var declared = body(declare(30_000).expectStatus().isCreated());

		assertThat(declared).containsOnlyKeys("id", "amount", "currency", "repaidOn", "status", "declaredAt",
				"answeredAt", "disputeReason").containsEntry("amount", 30_000).containsEntry("currency", "XAF")
				.containsEntry("repaidOn", TODAY.toString()).containsEntry("status", "DECLARED");
		expectLoan("ONGOING", 0, 30_000, 330_000);

		answer(declared.get("id"), "confirm").expectStatus().isOk().expectBody()
				.jsonPath("$.status").isEqualTo("CONFIRMED");

		expectLoan("ONGOING", 30_000, 0, 300_000);
		investor.get(sent(request) + "/loan").expectBody()
				.jsonPath("$.installments[0].paid").isEqualTo(27_500)
				.jsonPath("$.installments[1].paid").isEqualTo(2_500);
		for (var history : List.of(company.browser().get(received(request) + "/repayments"),
				investor.get(sent(request) + "/repayments"))) {
			history.expectStatus().isOk().expectBody().jsonPath("$.totalItems").isEqualTo(1)
					.jsonPath("$.items[0].status").isEqualTo("CONFIRMED");
		}
	}

	@Test
	void theLoanCanBeRepaidEarly() {
		close().expectStatus().isCreated();

		answer(id(declare(330_000)), "confirm").expectStatus().isOk();

		expectLoan("REPAID", 330_000, 0, 0);
		expectRefused(declare(1), 422, "amount-above-remaining");
	}

	@Test
	void simultaneousRepaymentsNeverExceedTheTotal() throws Exception {
		close().expectStatus().isCreated();
		Callable<Integer> declaration = () -> status(declare(165_000));

		assertThat(simultaneously(List.of(declaration, declaration, declaration, declaration)))
				.containsExactlyInAnyOrder(201, 201, 422, 422);
		expectLoan("ONGOING", 0, 330_000, 330_000);
	}

	@Test
	void aDisputedRepaymentCanBeConfirmedOrCancelled() {
		close().expectStatus().isCreated();
		var first = id(declare(10_000));
		var second = id(declare(20_000));
		for (var id : List.of(first, second)) {
			investor.post(sent(request) + "/repayments/" + id + "/dispute", Map.of("reason", "Rien reçu"))
					.expectStatus().isOk().expectBody().jsonPath("$.status").isEqualTo("DISPUTED")
					.jsonPath("$.disputeReason").isEqualTo("Rien reçu");
		}

		answer(first, "confirm").expectStatus().isOk();
		cancel(second).expectStatus().isOk().expectBody().jsonPath("$.status").isEqualTo("CANCELLED");

		expectLoan("ONGOING", 10_000, 0, 320_000);
		for (var id : List.of(first, second)) {
			expectRefused(answer(id, "confirm"), 409, "repayment-closed");
			expectRefused(cancel(id), 409, "repayment-closed");
		}
	}

	/** Le retard disparaît dès que l'investisseur confirme assez d'argent. */
	@Test
	void signalsALateInstallment() {
		close().expectStatus().isCreated();
		database.update("update loan set started_on = ? where request_id = ?", TODAY.minusMonths(1).minusDays(1),
				UUID.fromString(request));

		expectLoan("LATE", 0, 0, 330_000);
		investor.get(sent(request) + "/loan").expectBody()
				.jsonPath("$.installments[0].late").isEqualTo(true)
				.jsonPath("$.installments[1].late").isEqualTo(false);

		answer(id(declare(27_500)), "confirm").expectStatus().isOk();

		expectLoan("ONGOING", 27_500, 0, 302_500);
	}

	/** L'argent dû doit rester suivi, quoi qu'il arrive au projet. */
	@Test
	void repaymentsContinueAfterTheWithdrawalAndTheLossOfVerification() {
		company.browser().post("/api/v1/companies/me/projects/" + project + "/withdraw").expectStatus().isOk();
		company.decide("reject");

		close().expectStatus().isCreated();
		answer(id(declare(30_000)), "confirm").expectStatus().isOk();

		expectLoan("ONGOING", 30_000, 0, 300_000);
	}

	static Stream<Arguments> invalidValues() {
		return Stream.of(Arguments.of("amount", null), Arguments.of("amount", 0), Arguments.of("amount", 1.5),
				Arguments.of("repaidOn", null), Arguments.of("repaidOn", TODAY.plusDays(1).toString()));
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void namesTheInvalidField(String field, Object value) {
		close().expectStatus().isCreated();
		var repayment = repayment(1_000);
		repayment.put(field, value);

		company.browser().post(received(request) + "/repayments", repayment).expectStatus().isBadRequest().expectBody()
				.jsonPath("$.errors.length()").isEqualTo(1)
				.jsonPath("$.errors[0].field").isEqualTo(field);
	}

	@Test
	void aRepaymentNeverPrecedesTheLoan() {
		close().expectStatus().isCreated();
		var repayment = repayment(1_000);
		repayment.put("repaidOn", TODAY.minusDays(1).toString());

		expectRefused(company.browser().post(received(request) + "/repayments", repayment), 422, "date-before-loan");
	}

	@Test
	void aDisputeNeedsAReason() {
		close().expectStatus().isCreated();
		var id = id(declare(1_000));

		investor.post(sent(request) + "/repayments/" + id + "/dispute", Map.of("reason", " ")).expectStatus()
				.isBadRequest().expectBody().jsonPath("$.errors[0].field").isEqualTo("reason");
	}

	@Test
	void nobodyReachesTheLoanOfOthers() {
		close().expectStatus().isCreated();
		var id = id(declare(1_000));
		var otherCompany = TestCompany.createVerified(port).browser();
		var otherInvestor = investorWithProfile();
		var otherRequest = accepted(otherInvestor, 100_000);

		expectRefused(otherCompany.get(received(request) + "/loan"), 404, "project-not-found");
		expectRefused(otherCompany.get(received(request) + "/repayments"), 404, "project-not-found");
		expectRefused(otherCompany.post(received(request) + "/close-disbursements"), 404, "project-not-found");
		expectRefused(otherCompany.post(received(request) + "/repayments", repayment(1)), 404, "project-not-found");
		expectRefused(otherCompany.post(received(request) + "/repayments/" + id + "/cancel"), 404, "project-not-found");
		for (var path : List.of("/loan", "/repayments")) {
			expectRefused(otherInvestor.get(sent(request) + path), 404, "investment-request-not-found");
		}
		for (var action : List.of("confirm", "dispute")) {
			var body = Map.of("reason", "Motif");
			expectRefused(otherInvestor.post(sent(request) + "/repayments/" + id + "/" + action, body), 404,
					"investment-request-not-found");
			// Le remboursement d'un autre, appelé par sa propre demande.
			expectRefused(otherInvestor.post(sent(otherRequest) + "/repayments/" + id + "/" + action, body), 404,
					"repayment-not-found");
		}
		expectRefused(company.browser().post(received(otherRequest) + "/repayments/" + id + "/cancel"), 404,
				"repayment-not-found");
		expectLoan("ONGOING", 0, 1_000, 330_000);
	}

	@Test
	void eachRoleHasItsOwnActions() {
		close().expectStatus().isCreated();
		var id = id(declare(1_000));
		var anonymous = new TestBrowser(port);

		for (var browser : List.of(investor, company.admin(), anonymous)) {
			var status = browser == anonymous ? 401 : 403;
			var code = browser == anonymous ? "not-authenticated" : "access-denied";
			expectRefused(browser.post(received(request) + "/close-disbursements"), status, code);
			expectRefused(browser.get(received(request) + "/loan"), status, code);
			expectRefused(browser.get(received(request) + "/repayments"), status, code);
			expectRefused(browser.post(received(request) + "/repayments", repayment(1)), status, code);
			expectRefused(browser.post(received(request) + "/repayments/" + id + "/cancel"), status, code);
		}
		for (var browser : List.of(company.browser(), company.admin(), anonymous)) {
			var status = browser == anonymous ? 401 : 403;
			var code = browser == anonymous ? "not-authenticated" : "access-denied";
			expectRefused(browser.get(sent(request) + "/loan"), status, code);
			expectRefused(browser.get(sent(request) + "/repayments"), status, code);
			expectRefused(browser.post(sent(request) + "/repayments/" + id + "/confirm"), status, code);
			expectRefused(browser.post(sent(request) + "/repayments/" + id + "/dispute", Map.of("reason", "Motif")),
					status, code);
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"page=-1", "page=10001", "size=0", "size=101"})
	void refusesAnInvalidPage(String parameter) {
		investor.get(sent(request) + "/repayments?" + parameter).expectStatus().isBadRequest();
		company.browser().get(received(request) + "/repayments?" + parameter).expectStatus().isBadRequest();
	}

	/** L'entreprise et l'investisseur voient le même prêt. */
	private void expectLoan(String status, long confirmed, long unconfirmed, long remaining) {
		for (var loan : List.of(company.browser().get(received(request) + "/loan"),
				investor.get(sent(request) + "/loan"))) {
			loan.expectStatus().isOk().expectBody()
					.jsonPath("$.status").isEqualTo(status)
					.jsonPath("$.repayments.confirmed").isEqualTo(confirmed)
					.jsonPath("$.repayments.unconfirmed").isEqualTo(unconfirmed)
					.jsonPath("$.remaining").isEqualTo(remaining);
		}
	}

	private void expectRemainingToFund(long amount) {
		company.browser().get("/api/v1/companies/me/projects/" + project).expectBody()
				.jsonPath("$.fundingNeed.remainingAmount").isEqualTo(amount);
	}

	private RestTestClient.ResponseSpec close() {
		return company.browser().post(received(request) + "/close-disbursements");
	}

	private RestTestClient.ResponseSpec declare(long amount) {
		return company.browser().post(received(request) + "/repayments", repayment(amount));
	}

	private RestTestClient.ResponseSpec cancel(String id) {
		return company.browser().post(received(request) + "/repayments/" + id + "/cancel");
	}

	private RestTestClient.ResponseSpec answer(Object id, String answer) {
		return investor.post(sent(request) + "/repayments/" + id + "/" + answer);
	}

	private static Map<String, Object> repayment(long amount) {
		return new HashMap<>(Map.of("amount", amount, "repaidOn", TODAY.toString()));
	}

	private static Map<String, Object> disbursement(long amount) {
		return Map.of("amount", amount, "receivedOn", TODAY.toString());
	}

	private String declareDisbursement(String requestId, long amount) {
		return id(company.browser().post(received(requestId) + "/disbursements", disbursement(amount)));
	}

	private void confirmDisbursement(long amount) {
		investor.post(sent(request) + "/disbursements/" + declareDisbursement(request, amount) + "/confirm")
				.expectStatus().isOk();
	}

	private String accepted(TestBrowser browser, long amount) {
		var id = id(browser.post("/api/v1/projects/" + project + "/investment-requests", Map.of("amount", amount)));
		company.browser().post(received(id) + "/accept").expectStatus().isOk();
		return id;
	}

	private TestBrowser investorWithProfile() {
		var browser = new TestBrowser(port).signUpAs("INVESTOR");
		browser.post("/api/v1/investors", Map.of("type", "ORGANIZATION", "name", "Fonds Exemple",
				"phone", "+237690000000", "city", "Douala", "country", "CM")).expectStatus().isCreated();
		return browser;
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
