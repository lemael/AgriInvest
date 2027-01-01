package com.agriinvest.investment;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.agriinvest.IntegrationTest;
import com.agriinvest.TestBrowser;
import com.agriinvest.project.TestCompany;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Chaque projet de test recherche 1 000 000 FCFA à 10 % sur 12 mois, remboursés chaque mois. */
@IntegrationTest
class PortfolioIT {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Africa/Douala"));
	private static final String PORTFOLIO = "/api/v1/investors/me/portfolio";
	private static final String INVESTMENTS = "/api/v1/investors/me/investments";

	@Autowired
	private JdbcTemplate database;

	private int port;
	private TestCompany company;
	private TestBrowser investor;

	@BeforeEach
	void createACompanyAndAnInvestor(@LocalServerPort int port) {
		this.port = port;
		company = TestCompany.createVerified(port);
		investor = investorWithProfile();
	}

	@Test
	void anEmptyPortfolioHasNoMoney() {
		expectPortfolio(0, 0, 0, 0, 0, 0, 0, 0);
		investor.get(INVESTMENTS).expectStatus().isOk().expectBody().jsonPath("$.totalItems").isEqualTo(0);
	}

	/** Une demande ne compte qu'à partir du premier versement confirmé. */
	@Test
	void onlyConfirmedMoneyIsAnInvestment() {
		var request = accept("Poulailler", 600_000);
		var disbursement = declare(request, "disbursements", "receivedOn", 300_000);
		expectPortfolio(0, 0, 0, 0, 0, 0, 0, 0);

		investor.post(sent(request) + "/disbursements/" + disbursement + "/confirm").expectStatus().isOk();

		expectPortfolio(300_000, 300_000, 0, 0, 0, 0, 1, 0);
		var investment = investments("").getFirst();
		assertThat(investment).containsOnlyKeys("requestId", "project", "lent", "currency", "loan")
				.containsEntry("requestId", request.id()).containsEntry("lent", 300_000).containsEntry("currency", "XAF")
				.containsEntry("loan", null);
		assertThat(investment.get("project")).isEqualTo(Map.of("id", request.project(), "title", "Poulailler",
				"available", true, "company", Map.of("id", company.id(), "name", "AgroPlus", "verified", true)));
	}

	@Test
	void describesALoan() {
		var request = lend("Poulailler", 300_000);
		repay(request, 30_000);
		declare(request, "repayments", "repaidOn", 5_000);

		var loan = map(investments("").getFirst().get("loan"));

		assertThat(loan).containsOnlyKeys("status", "startedOn", "totalToRepay", "repayments", "remaining", "overdue",
				"gain", "nextInstallment").containsEntry("status", "ONGOING")
				.containsEntry("startedOn", TODAY.toString()).containsEntry("totalToRepay", 330_000)
				.containsEntry("repayments", Map.of("confirmed", 30_000, "unconfirmed", 5_000))
				.containsEntry("remaining", 300_000).containsEntry("overdue", 0).containsEntry("gain", 0)
				.containsEntry("nextInstallment", Map.of("dueOn", TODAY.plusMonths(2).toString(), "amount", 27_500,
						"paid", 2_500, "late", false));
		expectPortfolio(300_000, 0, 30_000, 300_000, 0, 0, 1, 0);
	}

	/** Le capital est rendu d'abord : le gain d'un prêt ne cache jamais le capital manquant d'un autre. */
	@Test
	void theGainOfEachLoanStartsAfterItsCapital() {
		var first = lend("Poulailler", 300_000);
		lend("Étable", 200_000);
		repay(first, 300_000);
		expectPortfolio(500_000, 0, 300_000, 250_000, 0, 0, 2, 0);

		repay(first, 10_000);
		expectPortfolio(500_000, 0, 310_000, 240_000, 0, 10_000, 2, 0);

		repay(first, 20_000);
		expectPortfolio(500_000, 0, 330_000, 220_000, 0, 30_000, 2, 0);
		var repaid = map(investments("").getLast().get("loan"));
		assertThat(repaid).containsEntry("status", "REPAID").containsEntry("gain", 30_000)
				.containsEntry("nextInstallment", null);
	}

	@Test
	void addsUpTheLateMoney() {
		var late = lend("Poulailler", 300_000);
		lend("Étable", 200_000);
		repay(late, 30_000);
		database.update("update loan set started_on = ? where request_id = ?", TODAY.minusMonths(2).minusDays(1),
				UUID.fromString(late.id()));

		// Deux échéances de 27 500 dépassées, dont 30 000 sont payés.
		expectPortfolio(500_000, 0, 30_000, 520_000, 25_000, 0, 2, 1);
		var loan = map(investments("").getLast().get("loan"));
		assertThat(loan).containsEntry("status", "LATE").containsEntry("overdue", 25_000);
		assertThat(map(loan.get("nextInstallment"))).containsEntry("late", true);
	}

	/** L'investisseur ne perd jamais la trace de son argent. */
	@Test
	void keepsTheInvestmentWhenTheProjectAndTheCompanyDisappear() {
		var request = lend("Poulailler", 300_000);
		company.browser().post("/api/v1/companies/me/projects/" + request.project() + "/withdraw").expectStatus().isOk();
		company.decide("reject");

		assertThat(investments("").getFirst().get("project")).isEqualTo(Map.of("id", request.project(), "title",
				"Poulailler", "available", false, "company",
				Map.of("id", company.id(), "name", "AgroPlus", "verified", false)));
		expectPortfolio(300_000, 0, 0, 330_000, 0, 0, 1, 0);
	}

	@Test
	void ignoresRequestsWithoutMoney() {
		ask("En attente", 100_000);
		var unpaid = accept("Jamais versée", 100_000);
		company.browser().post(received(unpaid) + "/mark-unpaid").expectStatus().isOk();
		accept("Acceptée", 100_000);

		expectPortfolio(0, 0, 0, 0, 0, 0, 0, 0);
		assertThat(investments("")).isEmpty();
	}

	@Test
	void listsTheMostRecentInvestmentsFirstOnePageAtATime() {
		for (var title : List.of("Premier", "Deuxième", "Troisième")) {
			lend(title, 100_000);
		}

		assertThat(investments("size=2")).extracting(item -> map(item.get("project")).get("title"))
				.containsExactly("Troisième", "Deuxième");
		assertThat(investments("size=2&page=1")).extracting(item -> map(item.get("project")).get("title"))
				.containsExactly("Premier");
		investor.get(INVESTMENTS + "?size=2").expectBody().jsonPath("$.totalItems").isEqualTo(3);
	}

	@Test
	void eachInvestorSeesOnlyTheirOwnMoney() {
		lend("Poulailler", 300_000);
		investor = investorWithProfile();

		expectPortfolio(0, 0, 0, 0, 0, 0, 0, 0);
		assertThat(investments("")).isEmpty();
	}

	@Test
	void onlyInvestorsWithAProfileHaveAPortfolio() {
		var withoutProfile = new TestBrowser(port).signUpAs("INVESTOR");
		for (var uri : List.of(PORTFOLIO, INVESTMENTS)) {
			expectRefused(withoutProfile.get(uri), 404, "investor-not-found");
			expectRefused(company.browser().get(uri), 403, "access-denied");
			expectRefused(company.admin().get(uri), 403, "access-denied");
			expectRefused(new TestBrowser(port).get(uri), 401, "not-authenticated");
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"page=-1", "page=10001", "size=0", "size=101"})
	void refusesAnInvalidPage(String parameter) {
		investor.get(INVESTMENTS + "?" + parameter).expectStatus().isBadRequest();
	}

	private void expectPortfolio(long lent, long notStarted, long repaid, long remaining, long overdue, long gain,
			int investments, int lateLoans) {
		assertThat(body(investor.get(PORTFOLIO).expectStatus().isOk())).usingRecursiveComparison()
				.isEqualTo(Map.of("lent", (int) lent, "notStarted", (int) notStarted, "repaid", (int) repaid,
						"remaining", (int) remaining, "overdue", (int) overdue, "gain", (int) gain, "currency", "XAF",
						"investmentCount", investments, "lateLoanCount", lateLoans));
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> investments(String parameters) {
		return (List<Map<String, Object>>) body(investor.get(INVESTMENTS + "?" + parameters).expectStatus().isOk())
				.get("items");
	}

	private record Request(String project, String id) {
	}

	private Request ask(String title, long amount) {
		var project = company.publish(title, 1_000_000, 12, "MONTHLY");
		return new Request(project, id(investor.post("/api/v1/projects/" + project + "/investment-requests",
				Map.of("amount", amount))));
	}

	private Request accept(String title, long amount) {
		var request = ask(title, amount);
		company.browser().post(received(request) + "/accept").expectStatus().isOk();
		return request;
	}

	private Request lend(String title, long amount) {
		var request = accept(title, amount);
		investor.post(sent(request) + "/disbursements/" + declare(request, "disbursements", "receivedOn", amount)
				+ "/confirm").expectStatus().isOk();
		company.browser().post(received(request) + "/close-disbursements").expectStatus().isCreated();
		return request;
	}

	private void repay(Request request, long amount) {
		investor.post(sent(request) + "/repayments/" + declare(request, "repayments", "repaidOn", amount) + "/confirm")
				.expectStatus().isOk();
	}

	private String declare(Request request, String kind, String dateField, long amount) {
		return id(company.browser().post(received(request) + "/" + kind,
				Map.of("amount", amount, dateField, TODAY.toString())));
	}

	private TestBrowser investorWithProfile() {
		var browser = new TestBrowser(port).signUpAs("INVESTOR");
		browser.post("/api/v1/investors", Map.of("type", "ORGANIZATION", "name", "Fonds Exemple",
				"phone", "+237690000000", "city", "Douala", "country", "CM")).expectStatus().isCreated();
		return browser;
	}

	private static String received(Request request) {
		return "/api/v1/companies/me/projects/" + request.project() + "/investment-requests/" + request.id();
	}

	private static String sent(Request request) {
		return "/api/v1/investment-requests/" + request.id();
	}

	private static String id(RestTestClient.ResponseSpec created) {
		return (String) body(created.expectStatus().isCreated()).get("id");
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
}
