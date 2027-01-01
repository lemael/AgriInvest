package com.agriinvest.project;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.agriinvest.TestBrowser;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Entreprise de test, avec son compte et un administrateur pour la vérifier. */
public record TestCompany(TestBrowser browser, TestBrowser admin, String id) {

	private static final String MY_PROJECTS = "/api/v1/companies/me/projects";

	/** Crée une entreprise qui attend sa vérification. */
	public static TestCompany create(int port, String sector, String region) {
		var browser = new TestBrowser(port).signUpAs("COMPANY");
		var id = id(browser.post("/api/v1/companies", Map.of("name", "AgroPlus", "legalForm", "GIC", "sector", sector,
				"city", "Ville", "region", region, "taxNumber", "M1")));
		return new TestCompany(browser, new TestBrowser(port).loginAsAdmin(), id);
	}

	public static TestCompany createVerified(int port) {
		var company = create(port, "LIVESTOCK", "WEST");
		company.decide("approve");
		return company;
	}

	/** {@code approve} ou {@code reject}. */
	public void decide(String decision) {
		var review = "/api/v1/admin/companies/" + id;
		var version = body(admin.get(review).expectStatus().isOk()).get("version");
		admin.post(review + "/" + decision, Map.of("version", version, "reason", "Motif")).expectStatus().isOk();
	}

	public String draft(String title, long amount) {
		return draft(title, amount, 12, "AT_END");
	}

	public String publish(String title, long amount) {
		return publish(title, amount, 12, "AT_END");
	}

	public String publish(String title, long amount, int durationMonths, String repaymentMode) {
		var project = draft(title, amount, durationMonths, repaymentMode);
		browser.post(MY_PROJECTS + "/" + project + "/publish").expectStatus().isOk();
		return project;
	}

	private String draft(String title, long amount, int durationMonths, String repaymentMode) {
		var project = id(browser.post(MY_PROJECTS, Map.of("title", title, "description", "Agrandir l'élevage.")));
		var need = new HashMap<>(FundingNeedIT.need());
		need.putAll(Map.of("amount", amount, "durationMonths", durationMonths, "repaymentMode", repaymentMode,
				"expenses", List.of(Map.of("label", "Poussins", "amount", amount))));
		browser.put(MY_PROJECTS + "/" + project + "/funding-need", need).expectStatus().isOk();
		return project;
	}

	private static String id(RestTestClient.ResponseSpec created) {
		return (String) body(created.expectStatus().isCreated()).get("id");
	}

	private static Map<?, ?> body(RestTestClient.ResponseSpec response) {
		return response.expectBody(Map.class).returnResult().getResponseBody();
	}
}
