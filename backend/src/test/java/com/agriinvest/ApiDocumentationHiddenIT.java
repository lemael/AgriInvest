package com.agriinvest;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

/** Sans réglage, donc en production, la documentation de l'API n'existe pas. */
@IntegrationTest
class ApiDocumentationHiddenIT {

	@LocalServerPort
	int port;

	@ParameterizedTest
	@ValueSource(strings = {"/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/swagger-config", "/swagger-ui.html",
			"/swagger-ui/index.html"})
	void isHiddenEvenFromAnAdministrator(String path) {
		new TestBrowser(port).get(path).expectStatus().isUnauthorized();
		new TestBrowser(port).loginAsAdmin().get(path).expectStatus().isNotFound();
	}
}
