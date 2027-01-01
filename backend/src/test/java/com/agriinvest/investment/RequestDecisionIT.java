package com.agriinvest.investment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import com.agriinvest.IntegrationTest;
import com.agriinvest.TestBrowser;
import com.agriinvest.project.TestCompany;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Le projet de test recherche 1 000 000 FCFA, avec 50 000 FCFA au minimum par investisseur. */
@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class RequestDecisionIT {

	private static final String MY_REQUESTS = "/api/v1/investors/me/investment-requests";

	private int port;
	private TestCompany company;
	private String project;
	private TestBrowser investor;

	@BeforeEach
	void publishAProject(@LocalServerPort int port) {
		this.port = port;
		company = TestCompany.createVerified(port);
		project = company.publish("Poulailler", 1_000_000);
		investor = investorWithProfile();
	}

	/** Le téléphone et l'e-mail n'apparaissent qu'après l'acceptation (ADR-0015). */
	@Test
	void theCompanyReadsARequestWithoutTheContactDetails(CapturedOutput output) {
		var id = request(investor, 200_000);

		var received = received("").getFirst();

		assertThat(received).containsOnlyKeys("id", "amount", "currency", "status", "createdAt", "decidedAt",
				"rejectionReason", "unpaidAt", "disbursements", "investor").containsEntry("id", id).containsEntry("amount", 200_000)
				.containsEntry("currency", "XAF").containsEntry("status", "PENDING").containsEntry("decidedAt", null)
				.containsEntry("rejectionReason", null);
		assertThat(received.get("investor")).isEqualTo(investorSeenByTheCompany(null, null));
		assertThat(output).as("aucune donnée personnelle dans les journaux")
				.doesNotContain("Nom-Prive", "Prenom-Prive", "+237690000000");
	}

	@Test
	void acceptingRevealsTheContactDetailsAndReducesTheRemainingAmount() {
		var id = request(investor, 200_000);

		var accepted = body(accept(id).expectStatus().isOk());

		assertThat(accepted).containsEntry("status", "ACCEPTED").containsEntry("amount", 200_000);
		assertThat(accepted.get("decidedAt")).isNotNull();
		var email = body(investor.get("/api/v1/auth/me").expectStatus().isOk()).get("email");
		assertThat(accepted.get("investor")).isEqualTo(investorSeenByTheCompany("+237690000000", email));
		// La base arrondit l'heure à la microseconde.
		assertThat(received("").getFirst()).usingRecursiveComparison().ignoringFields("decidedAt").isEqualTo(accepted);
		investor.get(MY_REQUESTS).expectBody()
				.jsonPath("$.items[0].status").isEqualTo("ACCEPTED")
				.jsonPath("$.items[0].decidedAt").isNotEmpty();
		expectRemaining(800_000);
	}

	@Test
	void rejectingGivesTheReasonToTheInvestorWhoMayAskAgain() {
		var id = request(investor, 200_000);

		var rejected = body(reject(id, "  Montant trop faible  ").expectStatus().isOk());

		assertThat(rejected).containsEntry("status", "REJECTED").containsEntry("rejectionReason", "Montant trop faible");
		assertThat(rejected.get("investor")).isEqualTo(investorSeenByTheCompany(null, null));
		investor.get(MY_REQUESTS).expectBody()
				.jsonPath("$.items[0].status").isEqualTo("REJECTED")
				.jsonPath("$.items[0].rejectionReason").isEqualTo("Montant trop faible")
				.jsonPath("$.items[0].decidedAt").isNotEmpty();
		expectRemaining(1_000_000);
		request(investor, 300_000);
	}

	@ParameterizedTest
	@ValueSource(strings = {"", "   ", "trop long"})
	void aRejectionNeedsAReason(String reason) {
		var id = request(investor, 200_000);
		var sent = reason.equals("trop long") ? "a".repeat(1001) : reason;

		reject(id, sent).expectStatus().isBadRequest().expectBody()
				.jsonPath("$.code").isEqualTo("validation-failed")
				.jsonPath("$.errors[0].field").isEqualTo("reason");
	}

	@Test
	void aDecisionIsFinal() {
		var accepted = request(investor, 200_000);
		accept(accepted).expectStatus().isOk();
		var rejected = request(investorWithProfile(), 200_000);
		reject(rejected, "Motif").expectStatus().isOk();

		for (var id : List.of(accepted, rejected)) {
			expectRefused(accept(id), 409, "investment-request-not-pending");
			expectRefused(reject(id, "Motif"), 409, "investment-request-not-pending");
		}
		expectRefused(cancel(investor, accepted), 409, "investment-request-not-pending");
		expectRemaining(800_000);
	}

	@Test
	void neverAcceptsMoreThanTheRemainingAmount() {
		var tooMuch = request(investorWithProfile(), 900_000);
		accept(request(investor, 200_000)).expectStatus().isOk();

		expectRefused(accept(tooMuch), 422, "amount-above-need");

		assertThat(received("status=PENDING")).extracting(request -> request.get("id")).containsExactly(tooMuch);
		expectRemaining(800_000);
	}

	@Test
	void simultaneousAcceptancesNeverExceedTheFundingNeed() throws Exception {
		var requests = List.of(request(investorWithProfile(), 400_000), request(investorWithProfile(), 400_000),
				request(investorWithProfile(), 400_000), request(investorWithProfile(), 400_000));

		assertThat(simultaneously(requests.stream().<Callable<Integer>>map(id -> () -> status(accept(id))).toList()))
				.containsExactlyInAnyOrder(200, 200, 422, 422);
		expectRemaining(200_000);
	}

	@Test
	void simultaneousAcceptanceAndCancellationKeepOnlyOne() throws Exception {
		for (var attempt = 0; attempt < 10; attempt++) {
			var other = company.publish("Essai", 1_000_000);
			var id = id(investor.post(requests(other), Map.of("amount", 200_000)));

			var statuses = simultaneously(List.of(
					() -> status(company.browser().post(receivedBy(other) + "/" + id + "/accept")),
					() -> status(cancel(investor, id))));

			assertThat(statuses).containsExactlyInAnyOrder(200, 409);
			expectRemaining(other, statuses.getFirst() == 200 ? 800_000 : 1_000_000);
		}
	}

	@Test
	void aNewRequestFitsInTheRemainingAmount() {
		accept(request(investor, 970_000)).expectStatus().isOk();
		var other = investorWithProfile();

		// Le reste est inférieur au minimum : seul son montant exact est possible.
		expectRefused(ask(other, 50_000), 422, "amount-above-need");
		expectRefused(ask(other, 29_999), 422, "amount-below-minimum");
		accept(request(other, 30_000)).expectStatus().isOk();

		expectRemaining(0);
		expectRefused(ask(other, 50_000), 409, "project-fully-funded");
	}

	@Test
	void aFullyFundedProjectLeavesTheCatalogButStaysReadable() {
		var catalog = "/api/v1/projects?companyId=" + company.id();
		investor.get(catalog).expectBody().jsonPath("$.totalItems").isEqualTo(1);

		accept(request(investor, 1_000_000)).expectStatus().isOk();

		investor.get(catalog).expectBody().jsonPath("$.totalItems").isEqualTo(0);
		expectRemaining(0);
	}

	@Test
	void aWithdrawnProjectOnlyAllowsRejections() {
		var id = request(investor, 200_000);
		company.browser().post("/api/v1/companies/me/projects/" + project + "/withdraw").expectStatus().isOk();

		expectRefused(accept(id), 409, "project-not-published");
		reject(id, "Projet retiré").expectStatus().isOk();
	}

	@Test
	void aCompanyThatLostItsVerificationOnlyRejects() {
		var id = request(investor, 200_000);
		company.decide("reject");

		expectRefused(accept(id), 422, "company-not-verified");
		reject(id, "Motif").expectStatus().isOk();
	}

	@Test
	void hidesCancelledRequests() {
		var id = request(investor, 200_000);
		cancel(investor, id).expectStatus().isOk();

		assertThat(received("")).isEmpty();
		assertThat(received("status=CANCELLED")).isEmpty();
		// L'entreprise a pu l'ouvrir juste avant son annulation.
		expectRefused(accept(id), 409, "investment-request-not-pending");
		expectRefused(reject(id, "Motif"), 409, "investment-request-not-pending");
	}

	@Test
	void listsTheMostRecentRequestsFirstAndFiltersByStatus() {
		var first = request(investorWithProfile(), 100_000);
		var second = request(investorWithProfile(), 100_000);
		var third = request(investorWithProfile(), 100_000);
		accept(second).expectStatus().isOk();

		assertThat(received("size=2")).extracting(request -> request.get("id")).containsExactly(third, second);
		assertThat(received("size=2&page=1")).extracting(request -> request.get("id")).containsExactly(first);
		assertThat(received("status=PENDING")).extracting(request -> request.get("id")).containsExactly(third, first);
		assertThat(received("status=ACCEPTED")).extracting(request -> request.get("id")).containsExactly(second);
	}

	@Test
	void aCompanyNeverReachesTheRequestsOfAnother() {
		var id = request(investor, 200_000);
		var other = TestCompany.createVerified(port);
		var otherProject = receivedBy(other.publish("Étable", 1_000_000));

		expectRefused(other.browser().get(receivedBy(project)), 404, "project-not-found");
		for (var decision : List.of("accept", "reject")) {
			var body = Map.of("reason", "Motif");
			expectRefused(other.browser().post(receivedBy(project) + "/" + id + "/" + decision, body), 404,
					"project-not-found");
			// La demande d'une autre entreprise, appelée par son propre projet.
			expectRefused(other.browser().post(otherProject + "/" + id + "/" + decision, body), 404,
					"investment-request-not-found");
		}
		expectRefused(accept(UUID.randomUUID().toString()), 404, "investment-request-not-found");
		assertThat(received("").getFirst()).containsEntry("status", "PENDING");
	}

	@Test
	void onlyCompaniesHaveAccess() {
		var id = request(investor, 200_000);

		for (var browser : List.of(investor, company.admin())) {
			expectNoAccess(browser, id, 403, "access-denied");
		}
		expectNoAccess(new TestBrowser(port), id, 401, "not-authenticated");
	}

	@ParameterizedTest
	@ValueSource(strings = {"page=-1", "page=10001", "size=0", "size=101", "status=INCONNU"})
	void refusesInvalidParameters(String parameter) {
		company.browser().get(receivedBy(project) + "?" + parameter).expectStatus().isBadRequest();
	}

	private void expectNoAccess(TestBrowser browser, String id, int status, String code) {
		expectRefused(browser.get(receivedBy(project)), status, code);
		expectRefused(browser.post(receivedBy(project) + "/" + id + "/accept"), status, code);
		expectRefused(browser.post(receivedBy(project) + "/" + id + "/reject", Map.of("reason", "Motif")), status, code);
	}

	private void expectRemaining(long amount) {
		expectRemaining(project, amount);
	}

	/** L'investisseur et l'entreprise voient le même reste à financer. */
	private void expectRemaining(String projectId, long amount) {
		investor.get("/api/v1/projects/" + projectId).expectStatus().isOk().expectBody()
				.jsonPath("$.fundingNeed.remainingAmount").isEqualTo(amount);
		company.browser().get("/api/v1/companies/me/projects/" + projectId).expectBody()
				.jsonPath("$.fundingNeed.remainingAmount").isEqualTo(amount);
	}

	private static Map<String, Object> investorSeenByTheCompany(String phone, Object email) {
		var seen = new HashMap<String, Object>();
		seen.put("type", "INDIVIDUAL");
		seen.put("name", "Nom-Prive");
		seen.put("firstName", "Prenom-Prive");
		seen.put("city", "Douala");
		seen.put("country", "CM");
		seen.put("phone", phone);
		seen.put("email", email);
		return seen;
	}

	private TestBrowser investorWithProfile() {
		var browser = new TestBrowser(port).signUpAs("INVESTOR");
		browser.post("/api/v1/investors", Map.of("type", "INDIVIDUAL", "name", "Nom-Prive", "firstName", "Prenom-Prive",
				"phone", "+237690000000", "city", "Douala", "country", "CM")).expectStatus().isCreated();
		return browser;
	}

	private static List<Integer> simultaneously(List<Callable<Integer>> actions) throws InterruptedException {
		try (var executor = Executors.newFixedThreadPool(actions.size())) {
			return executor.invokeAll(actions).stream().map(future -> future.resultNow()).toList();
		}
	}

	private static int status(RestTestClient.ResponseSpec response) {
		return response.returnResult(String.class).getStatus().value();
	}

	private RestTestClient.ResponseSpec ask(TestBrowser browser, long amount) {
		return browser.post(requests(project), Map.of("amount", amount));
	}

	private String request(TestBrowser browser, long amount) {
		return id(ask(browser, amount));
	}

	private RestTestClient.ResponseSpec accept(String id) {
		return company.browser().post(receivedBy(project) + "/" + id + "/accept");
	}

	private RestTestClient.ResponseSpec reject(String id, String reason) {
		return company.browser().post(receivedBy(project) + "/" + id + "/reject", Map.of("reason", reason));
	}

	private static RestTestClient.ResponseSpec cancel(TestBrowser browser, String id) {
		return browser.post("/api/v1/investment-requests/" + id + "/cancel");
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> received(String parameters) {
		return (List<Map<String, Object>>) body(company.browser().get(receivedBy(project) + "?" + parameters)
				.expectStatus().isOk()).get("items");
	}

	private static String requests(String projectId) {
		return "/api/v1/projects/" + projectId + "/investment-requests";
	}

	private static String receivedBy(String projectId) {
		return "/api/v1/companies/me/projects/" + projectId + "/investment-requests";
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
