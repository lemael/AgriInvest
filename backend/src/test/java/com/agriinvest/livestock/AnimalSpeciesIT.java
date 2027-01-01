package com.agriinvest.livestock;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import com.agriinvest.IntegrationTest;
import com.agriinvest.TestBrowser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

@IntegrationTest
class AnimalSpeciesIT {

	private static final String SPECIES = "/api/v1/animal-species";

	@LocalServerPort
	int port;

	@ParameterizedTest
	@ValueSource(strings = {"COMPANY", "INVESTOR"})
	void everyAccountReadsTheSpeciesAndTheirBreeds(String role) {
		var species = new TestBrowser(port).signUpAs(role).get(SPECIES).expectStatus().isOk()
				.expectBody(List.class).returnResult().getResponseBody();

		// Triées par nom français, comme elles seront affichées.
		assertThat(species).isEqualTo(List.of(
				species("CATTLE", "Bovin", "CATTLE", breed("HOLSTEIN", "Holstein")),
				species("GOAT", "Chèvre", "GOAT"),
				species("SHEEP", "Mouton", "SHEEP"),
				species("FISH", "Poisson", "FISH"),
				species("PIG", "Porc", "PIG"),
				species("CHICKEN", "Poulet", "POULTRY", breed("COBB_500", "Cobb 500"), breed("ROSS_308", "Ross 308"))));
	}

	@Test
	void anAnonymousVisitorHasNoAccess() {
		new TestBrowser(port).get(SPECIES).expectStatus().isUnauthorized();
	}

	private static Map<String, Object> species(String code, String name, String farmingType, Object... breeds) {
		return Map.of("code", code, "name", name, "farmingType", farmingType, "breeds", List.of(breeds));
	}

	private static Map<String, Object> breed(String code, String name) {
		return Map.of("code", code, "name", name);
	}
}
