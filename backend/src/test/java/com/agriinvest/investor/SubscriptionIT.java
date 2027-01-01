package com.agriinvest.investor;

import static org.assertj.core.api.Assertions.assertThat;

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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class SubscriptionIT {

	private static final String MY_SUBSCRIPTIONS = "/api/v1/investors/me/subscriptions";
	private static final String MY_SUBSCRIBERS = "/api/v1/companies/me/subscribers";

	private int port;
	private TestBrowser investor;
	private TestCompany company;

	@BeforeEach
	void createAVerifiedCompany(@LocalServerPort int port) {
		this.port = port;
		investor = new TestBrowser(port).signUpAs("INVESTOR");
		company = TestCompany.createVerified(port);
	}

	/** Aucun profil d'investisseur n'est demandé (ADR-0013). */
	@Test
	void subscribesThenUnsubscribesWithoutAProfile() {
		expectSubscribed(false);

		investor.put(subscription(company), Map.of()).expectStatus().isNoContent();
		expectSubscribed(true);
		expectSubscribers(1);

		investor.delete(subscription(company)).expectStatus().isNoContent();
		expectSubscribed(false);
		expectSubscribers(0);
	}

	@Test
	void repeatingAnActionChangesNothing() {
		investor.delete(subscription(company)).expectStatus().isNoContent();
		investor.put(subscription(company), Map.of()).expectStatus().isNoContent();
		investor.put(subscription(company), Map.of()).expectStatus().isNoContent();

		expectSubscribers(1);
	}

	@Test
	void simultaneousSubscriptionsCountOnce() throws Exception {
		Callable<Integer> subscribe = () -> investor.put(subscription(company), Map.of()).returnResult(String.class)
				.getStatus().value();

		try (var executor = Executors.newFixedThreadPool(4)) {
			var statuses = executor.invokeAll(List.of(subscribe, subscribe, subscribe, subscribe)).stream()
					.map(future -> future.resultNow()).toList();

			assertThat(statuses).containsOnly(204);
		}
		expectSubscribers(1);
	}

	@Test
	void listsTheFollowedCompaniesMostRecentFirst() {
		var second = TestCompany.createVerified(port);
		var third = TestCompany.createVerified(port);
		for (var followed : List.of(company, second, third)) {
			investor.put(subscription(followed), Map.of()).expectStatus().isNoContent();
		}

		investor.get(MY_SUBSCRIPTIONS + "?size=2").expectStatus().isOk().expectBody()
				.jsonPath("$.items[*].company.id").isEqualTo(List.of(third.id(), second.id()))
				.jsonPath("$.items[0].subscribedAt").isNotEmpty()
				.jsonPath("$.totalItems").isEqualTo(3);
		var lastPage = body(investor.get(MY_SUBSCRIPTIONS + "?size=2&page=1").expectStatus().isOk());
		var oldest = (Map<?, ?>) ((List<?>) lastPage.get("items")).getFirst();
		// Seulement les informations publiques de l'entreprise (ADR-0006).
		assertThat(((Map<?, ?>) oldest.get("company")).keySet()).extracting(Object::toString)
				.containsExactlyInAnyOrder("id", "name", "sector", "city", "region", "foundedOn", "employeeCount",
						"totalAreaHa", "website");
	}

	@Test
	void eachInvestorManagesOnlyTheirOwnSubscriptions() {
		var other = new TestBrowser(port).signUpAs("INVESTOR");
		investor.put(subscription(company), Map.of()).expectStatus().isNoContent();
		other.delete(subscription(company)).expectStatus().isNoContent();

		expectSubscribed(true);
		other.get(MY_SUBSCRIPTIONS).expectBody().jsonPath("$.totalItems").isEqualTo(0);

		other.put(subscription(company), Map.of()).expectStatus().isNoContent();
		expectSubscribers(2);
	}

	/** L'entreprise ne voit qu'un nombre, jamais l'identité de ses abonnés (ADR-0013). */
	@Test
	void theCompanySeesOnlyTheNumberOfItsSubscribers() {
		investor.put(subscription(company), Map.of()).expectStatus().isNoContent();
		var other = TestCompany.createVerified(port);

		assertThat(body(company.browser().get(MY_SUBSCRIBERS).expectStatus().isOk())).isEqualTo(Map.of("count", 1));
		assertThat(body(other.browser().get(MY_SUBSCRIBERS).expectStatus().isOk())).isEqualTo(Map.of("count", 0));
		expectRefused(new TestBrowser(port).signUpAs("COMPANY").get(MY_SUBSCRIBERS), 404, "company-not-found");
	}

	@Test
	void anUnknownOrUnverifiedCompanyCannotBeFollowed() {
		var pending = TestCompany.create(port, "LIVESTOCK", "WEST");

		for (var id : List.of(pending.id(), UUID.randomUUID().toString())) {
			expectRefused(investor.put("/api/v1/companies/" + id + "/subscription", Map.of()), 404, "company-not-found");
			expectRefused(investor.get("/api/v1/companies/" + id + "/subscription"), 404, "company-not-found");
		}
	}

	@Test
	void aCompanyThatLosesItsVerificationIsHiddenButKeepsItsSubscribers() {
		investor.put(subscription(company), Map.of()).expectStatus().isNoContent();
		company.decide("reject");

		investor.get(MY_SUBSCRIPTIONS).expectBody()
				.jsonPath("$.items").isEmpty()
				.jsonPath("$.totalItems").isEqualTo(0);
		company.decide("approve");
		investor.get(MY_SUBSCRIPTIONS).expectBody().jsonPath("$.totalItems").isEqualTo(1);

		company.decide("reject");
		investor.delete(subscription(company)).expectStatus().isNoContent();
		expectSubscribers(0);
	}

	@Test
	void eachRoleHasItsOwnAccess() {
		for (var browser : List.of(company.browser(), company.admin())) {
			expectNoInvestorAccess(browser, 403, "access-denied");
		}
		expectNoInvestorAccess(new TestBrowser(port), 401, "not-authenticated");

		expectRefused(investor.get(MY_SUBSCRIBERS), 403, "access-denied");
		expectRefused(company.admin().get(MY_SUBSCRIBERS), 403, "access-denied");
		expectRefused(new TestBrowser(port).get(MY_SUBSCRIBERS), 401, "not-authenticated");
	}

	@ParameterizedTest
	@ValueSource(strings = {"page=-1", "page=10001", "size=0", "size=101"})
	void refusesAnInvalidPage(String parameter) {
		investor.get(MY_SUBSCRIPTIONS + "?" + parameter).expectStatus().isBadRequest();
	}

	private void expectSubscribed(boolean subscribed) {
		assertThat(body(investor.get(subscription(company)).expectStatus().isOk()))
				.isEqualTo(Map.of("subscribed", subscribed));
	}

	private void expectSubscribers(int count) {
		company.browser().get(MY_SUBSCRIBERS).expectStatus().isOk().expectBody().jsonPath("$.count").isEqualTo(count);
	}

	private void expectNoInvestorAccess(TestBrowser browser, int status, String code) {
		expectRefused(browser.put(subscription(company), Map.of()), status, code);
		expectRefused(browser.delete(subscription(company)), status, code);
		expectRefused(browser.get(subscription(company)), status, code);
		expectRefused(browser.get(MY_SUBSCRIPTIONS), status, code);
	}

	private static String subscription(TestCompany company) {
		return "/api/v1/companies/" + company.id() + "/subscription";
	}

	private static void expectRefused(RestTestClient.ResponseSpec response, int status, String code) {
		response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> body(RestTestClient.ResponseSpec response) {
		return response.expectBody(Map.class).returnResult().getResponseBody();
	}
}
