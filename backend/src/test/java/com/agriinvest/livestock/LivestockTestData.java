package com.agriinvest.livestock;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.agriinvest.TestBrowser;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Données de départ communes aux tests d'élevage. */
final class LivestockTestData {

	private LivestockTestData() {
	}

	static TestBrowser companyWithProfile(int port) {
		var browser = new TestBrowser(port).signUpAs("COMPANY");
		browser.post("/api/v1/companies", Map.of("name", "AgroPlus", "legalForm", "GIC", "sector", "LIVESTOCK",
				"city", "Bafia", "region", "Centre")).expectStatus().isCreated();
		return browser;
	}

	static String createFarm(TestBrowser company, String... species) {
		return id(company.post("/api/v1/livestock-farms", Map.of("name", "Ferme", "speciesCodes", List.of(species))));
	}

	/** Lot de poulets avec seulement les informations obligatoires. */
	static Map<String, Object> batch(String name, int initialCount, LocalDate arrivedOn) {
		var batch = new HashMap<String, Object>();
		batch.put("name", name);
		batch.put("speciesCode", "CHICKEN");
		batch.put("stage", "GROWING");
		batch.put("initialCount", initialCount);
		batch.put("arrivedOn", arrivedOn.toString());
		return batch;
	}

	static String id(RestTestClient.ResponseSpec response) {
		return (String) response.expectStatus().isCreated().expectBody(Map.class).returnResult()
				.getResponseBody().get("id");
	}
}
