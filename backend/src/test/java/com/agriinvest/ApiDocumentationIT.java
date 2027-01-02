package com.agriinvest;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.MethodParameter;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Documentation de l'API activée, comme avec le profil {@code dev}. */
@IntegrationTest
@TestPropertySource(properties = {"springdoc.api-docs.enabled=true", "springdoc.swagger-ui.enabled=true"})
class ApiDocumentationIT {

	@LocalServerPort
	int port;

	@Autowired
	@Qualifier("requestMappingHandlerMapping")
	RequestMappingHandlerMapping routes;

	private TestBrowser visitor;
	private String source;
	private JsonNode document;

	@BeforeEach
	void readDocument() {
		visitor = new TestBrowser(port);
		source = visitor.get("/v3/api-docs").expectStatus().isOk()
				.expectBody(String.class).returnResult().getResponseBody();
		document = JsonMapper.shared().readTree(source);
	}

	@Test
	void isReadableWithoutSigningIn() {
		visitor.get("/swagger-ui/index.html").expectStatus().isOk();
		visitor.get("/api/v1/auth/me").expectStatus().isUnauthorized();
	}

	/** Le frontend génère ses types depuis ce fichier. */
	@Test
	void matchesTheVersionedFile() throws IOException {
		var generated = Path.of("target/openapi.json");
		Files.writeString(generated, source.stripTrailing() + "\n");

		var versioned = Path.of(ApiContract.FILE);
		assertThat(Files.exists(versioned) ? JsonMapper.shared().readTree(Files.readString(versioned)) : null)
				.as("L'API a changé. Copier %s vers %s, puis relire la différence.", generated, versioned)
				.isEqualTo(document);
	}

	@Test
	void presentsTheApplication() {
		assertThat(document.at("/info/title").asString()).isEqualTo("API AgriInvest");
		assertThat(document.at("/info/version").asString()).isEqualTo("v1");
		assertThat(document.at("/servers/0/url").asString()).isEqualTo("/");
	}

	@Test
	void givesEachOperationAStableName() {
		var names = operations().map(operation -> operation.path("operationId").asString()).toList();

		assertThat(names).doesNotHaveDuplicates().allMatch(name -> name.matches("[a-zA-Z]+"))
				.contains("projectCatalogRead", "animalBatchRead", "logout");
	}

	@Test
	void describesOnlyJson() {
		assertThat(operations().flatMap(operation -> operation.path("responses").valueStream())
				.flatMap(response -> response.path("content").propertyNames().stream()))
				.isNotEmpty().containsOnly("application/json");
	}

	@Test
	void describesTheErrorsOfEachOperation() {
		assertThat(operations()).allSatisfy(operation ->
				assertThat(operation.at("/responses/default/$ref").asString())
						.isEqualTo("#/components/responses/Problem"));
		assertThat(document.at("/components/responses/Problem/content").propertyNames())
				.containsExactly("application/problem+json");
		assertThat(strings(document.at("/components/schemas/Problem/required")))
				.containsExactlyInAnyOrder("title", "status", "detail", "code");
	}

	@Test
	void tellsWhichRoleIsRequired() {
		assertThat(document.at("/paths/~1api~1v1~1investors~1me~1portfolio/get/description").asString())
				.isEqualTo("Réservé au rôle INVESTOR.");
		assertThat(document.at("/paths/~1api~1v1~1animal-species/get").has("description")).isFalse();
	}

	@Test
	void describesEachCatalogFilter() {
		assertThat(document.at("/paths/~1api~1v1~1projects/get/parameters").valueStream()
				.map(parameter -> parameter.path("name").asString()))
				.containsExactlyInAnyOrder("sector", "region", "companyId", "minAmount", "maxAmount",
						"maxDurationMonths", "repaymentMode", "page", "size");
	}

	/** Le compte connecté vient de la session : le décrire laisserait croire que le client peut le choisir. */
	@Test
	void neverDescribesTheSignedInAccountAsAParameter() {
		assertThat(operations().flatMap(operation -> operation.path("parameters").valueStream())
				.map(parameter -> parameter.path("name").asString()))
				.isNotEmpty().doesNotContain("email", "role", "account");
	}

	/** Un champ de réponse est toujours envoyé, même vide. */
	@Test
	void distinguishesEmptyFieldsFromMissingOnes() {
		var project = document.at("/components/schemas/ProjectSummary");

		assertThat(strings(project.path("required"))).containsExactlyInAnyOrderElementsOf(
				project.path("properties").propertyNames());
		assertThat(ApiContract.isNullable(project.at("/properties/publishedAt"))).isTrue();
		assertThat(ApiContract.isNullable(project.at("/properties/fundingNeed"))).isTrue();
		assertThat(ApiContract.isNullable(project.at("/properties/title"))).isFalse();
	}

	/** Dans un envoi, un champ est obligatoire, ou bien il peut être vide. */
	@Test
	void everyOptionalRequestFieldAcceptsNull() {
		var wrong = new ArrayList<String>();
		operations().map(operation -> operation.at("/requestBody/content/application~1json/schema/$ref"))
				.filter(JsonNode::isString).map(reference -> reference.asString().replaceFirst(".*/", "")).distinct()
				.forEach(name -> {
					var schema = document.path("components").path("schemas").path(name);
					var required = strings(schema.path("required"));
					schema.path("properties").forEachEntry((field, type) -> {
						if (required.contains(field) == ApiContract.isNullable(type)) {
							wrong.add(name + "." + field);
						}
					});
				});

		assertThat(wrong).isEmpty();
	}

	/** springdoc nomme un schéma d'après sa classe : deux classes du même nom n'en donneraient qu'un, faux. */
	@Test
	void neverMixesTwoRequestsWithTheSameName() {
		var requests = routes.getHandlerMethods().values().stream()
				.flatMap(method -> Stream.of(method.getMethodParameters()))
				.filter(parameter -> parameter.hasParameterAnnotation(RequestBody.class))
				.map(MethodParameter::getParameterType).distinct().map(Class::getSimpleName).toList();

		assertThat(requests).isNotEmpty().doesNotHaveDuplicates();
	}

	private Stream<JsonNode> operations() {
		return document.path("paths").valueStream().flatMap(JsonNode::valueStream);
	}

	private static List<String> strings(JsonNode array) {
		return array.valueStream().map(JsonNode::asString).toList();
	}
}
