package com.agriinvest.project;

import static org.assertj.core.api.Assertions.assertThat;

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
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class FundingNeedIT {

	private static final String PROJECTS = "/api/v1/companies/me/projects";

	private int port;
	private TestBrowser company;
	private String companyId;
	private String project;

	@BeforeEach
	void createADraft(@LocalServerPort int port) {
		this.port = port;
		company = new TestBrowser(port).signUpAs("COMPANY");
		companyId = createProfile(company);
		project = PROJECTS + "/" + createProject(company);
	}

	@Test
	void describesTheLoan() {
		company.get(project).expectBody().jsonPath("$.fundingNeed").isEmpty();

		save(need()).expectStatus().isOk();

		company.get(project).expectStatus().isOk().expectBody()
				.jsonPath("$.status").isEqualTo("DRAFT")
				.jsonPath("$.fundingNeed.amount").isEqualTo(1_000_000)
				.jsonPath("$.fundingNeed.minimumInvestment").isEqualTo(50_000)
				.jsonPath("$.fundingNeed.interestRatePercent").isEqualTo(10)
				.jsonPath("$.fundingNeed.durationMonths").isEqualTo(12)
				.jsonPath("$.fundingNeed.repaymentMode").isEqualTo("AT_END")
				.jsonPath("$.fundingNeed.currency").isEqualTo("XAF")
				.jsonPath("$.fundingNeed.totalToRepay").isEqualTo(1_100_000)
				.jsonPath("$.fundingNeed.expenses").isEqualTo(
						List.of(expense("Poussins", 400_000), expense("Aliments", 600_000)));
	}

	@Test
	void savingAgainReplacesEverything() {
		save(need()).expectStatus().isOk();
		var changed = need();
		changed.put("amount", 300_000);
		changed.put("repaymentMode", "MONTHLY");
		changed.put("expenses", List.of(expense("Vaccins", 300_000)));

		save(changed).expectStatus().isOk();

		company.get(project).expectBody()
				.jsonPath("$.fundingNeed.amount").isEqualTo(300_000)
				.jsonPath("$.fundingNeed.repaymentMode").isEqualTo("MONTHLY")
				.jsonPath("$.fundingNeed.expenses").isEqualTo(List.of(expense("Vaccins", 300_000)));
	}

	@Test
	void changingTheTextKeepsTheFundingNeed() {
		save(need()).expectStatus().isOk();

		company.put(project, Map.of("title", "Autre titre", "description", "Autre description")).expectStatus().isOk();

		company.get(project).expectBody().jsonPath("$.fundingNeed.amount").isEqualTo(1_000_000);
	}

	@ParameterizedTest
	@CsvSource({"1000000,0,1000000", "1000000,7.25,1072500", "999,2.5,1024", "1001,50,1502"})
	void theTotalToRepayIsRoundedToTheFranc(int amount, double rate, int total) {
		var need = need();
		need.put("amount", amount);
		need.put("minimumInvestment", 1);
		need.put("interestRatePercent", rate);
		need.put("expenses", List.of(expense("Poussins", amount)));

		save(need).expectStatus().isOk().expectBody().jsonPath("$.fundingNeed.totalToRepay").isEqualTo(total);
	}

	@Test
	void expensesMustEqualTheAmount() {
		for (var second : List.of(599_999, 600_001)) {
			var need = need();
			need.put("expenses", List.of(expense("Poussins", 400_000), expense("Aliments", second)));
			expectRefused(save(need), 422, "expenses-total-mismatch");
		}
		company.get(project).expectBody().jsonPath("$.fundingNeed").isEmpty();
	}

	@Test
	void theMinimumCannotExceedTheAmount() {
		var need = need();
		need.put("minimumInvestment", 1_000_001);
		expectRefused(save(need), 422, "minimum-above-amount");

		need.put("minimumInvestment", 1_000_000);
		save(need).expectStatus().isOk();
	}

	@Test
	void aProjectIsPublishedOnlyWithItsFundingNeed() {
		verifyCompany();
		expectRefused(company.post(project + "/publish"), 422, "funding-need-missing");

		save(need()).expectStatus().isOk();
		company.post(project + "/publish").expectStatus().isOk();

		var changed = need();
		changed.put("interestRatePercent", 1);
		expectRefused(save(changed), 409, "project-not-draft");
		company.get(project).expectBody()
				.jsonPath("$.status").isEqualTo("PUBLISHED")
				.jsonPath("$.fundingNeed.interestRatePercent").isEqualTo(10);

		company.post(project + "/withdraw").expectStatus().isOk();
		expectRefused(save(changed), 409, "project-not-draft");
	}

	static Stream<Arguments> invalidValues() {
		return Stream.of(
				Arguments.of("amount", null, "amount"),
				Arguments.of("amount", 0, "amount"),
				Arguments.of("amount", 1000.5, "amount"),
				Arguments.of("minimumInvestment", null, "minimumInvestment"),
				Arguments.of("minimumInvestment", 0, "minimumInvestment"),
				Arguments.of("minimumInvestment", 0.5, "minimumInvestment"),
				Arguments.of("interestRatePercent", null, "interestRatePercent"),
				Arguments.of("interestRatePercent", -1, "interestRatePercent"),
				Arguments.of("interestRatePercent", 100.01, "interestRatePercent"),
				Arguments.of("interestRatePercent", 1.234, "interestRatePercent"),
				Arguments.of("durationMonths", null, "durationMonths"),
				Arguments.of("durationMonths", 0, "durationMonths"),
				Arguments.of("durationMonths", 121, "durationMonths"),
				Arguments.of("repaymentMode", null, "repaymentMode"),
				Arguments.of("expenses", null, "expenses"),
				Arguments.of("expenses", List.of(), "expenses"),
				Arguments.of("expenses", Arrays.asList(expense("Poussins", 1_000_000), null), "expenses[1]"),
				Arguments.of("expenses", List.of(expense("  ", 1_000_000)), "expenses[0].label"),
				Arguments.of("expenses", List.of(expense("a".repeat(201), 1_000_000)), "expenses[0].label"),
				Arguments.of("expenses", List.of(expense("Poussins", 0)), "expenses[0].amount"),
				Arguments.of("expenses", List.of(expense("Poussins", 10.5)), "expenses[0].amount"));
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void namesTheInvalidField(String field, Object value, String reportedField) {
		var need = need();
		need.put(field, value);

		save(need).expectStatus().isBadRequest().expectBody()
				.jsonPath("$.code").isEqualTo("validation-failed")
				.jsonPath("$.errors.length()").isEqualTo(1)
				.jsonPath("$.errors[0].field").value(String.class, name -> assertThat(name).startsWith(reportedField));
	}

	@Test
	void onlyTheOwnerHasAccess() {
		save(need()).expectStatus().isOk();
		var other = new TestBrowser(port).signUpAs("COMPANY");
		createProfile(other);

		expectRefused(other.put(project + "/funding-need", need()), 404, "project-not-found");
		expectRefused(other.put(PROJECTS + "/" + UUID.randomUUID() + "/funding-need", need()), 404, "project-not-found");
		for (var browser : List.of(new TestBrowser(port).signUpAs("INVESTOR"), new TestBrowser(port).loginAsAdmin())) {
			expectRefused(browser.put(project + "/funding-need", need()), 403, "access-denied");
		}
		expectRefused(new TestBrowser(port).put(project + "/funding-need", need()), 401, "not-authenticated");
	}

	private RestTestClient.ResponseSpec save(Map<String, Object> need) {
		return company.put(project + "/funding-need", need);
	}

	private void verifyCompany() {
		new TestBrowser(port).loginAsAdmin()
				.post("/api/v1/admin/companies/" + companyId + "/approve", Map.of("version", 0)).expectStatus().isOk();
	}

	private static void expectRefused(RestTestClient.ResponseSpec response, int status, String code) {
		response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
	}

	private static String createProfile(TestBrowser browser) {
		return id(browser.post("/api/v1/companies", Map.of("name", "AgroPlus", "legalForm", "GIC", "sector",
				"LIVESTOCK", "city", "Bafia", "region", "Centre")));
	}

	private static String createProject(TestBrowser browser) {
		return id(browser.post(PROJECTS, Map.of("title", "Nouveau poulailler", "description", "Agrandir l'élevage.")));
	}

	private static String id(RestTestClient.ResponseSpec response) {
		return (String) response.expectStatus().isCreated().expectBody(Map.class).returnResult()
				.getResponseBody().get("id");
	}

	static Map<String, Object> need() {
		var need = new HashMap<String, Object>();
		need.put("amount", 1_000_000);
		need.put("minimumInvestment", 50_000);
		need.put("interestRatePercent", 10);
		need.put("durationMonths", 12);
		need.put("repaymentMode", "AT_END");
		need.put("expenses", List.of(expense("Poussins", 400_000), expense("Aliments", 600_000)));
		return need;
	}

	private static Map<String, Object> expense(String label, Object amount) {
		return Map.of("label", label, "amount", amount);
	}
}
