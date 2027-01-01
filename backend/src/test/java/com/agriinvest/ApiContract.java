package com.agriinvest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Compare les échanges réels des tests avec la documentation de l'API, pour qu'elle ne mente jamais. */
final class ApiContract {

	static final String FILE = "openapi.json";

	private static final String PREFIX = "/api/v1/";

	private static final String REQUEST = "envoi";

	private final JsonNode document;

	private ApiContract(JsonNode document) {
		this.document = document;
	}

	static ApiContract load() {
		return new ApiContract(JsonMapper.shared().readTree(Path.of(FILE)));
	}

	static boolean isNullable(JsonNode schema) {
		return types(schema).contains("null")
				|| alternatives(schema).stream().anyMatch(ApiContract::isNullable);
	}

	/**
	 * Un envoi n'est comparé que si l'API l'a accepté : beaucoup de tests envoient exprès des données invalides.
	 * Ses contenus inconnus sont permis, car l'API les ignore.
	 */
	void verify(String method, String path, byte[] request, int status, byte[] response) {
		if (!path.startsWith(PREFIX)) {
			return;
		}
		var problems = new ArrayList<String>();
		if (status >= 400) {
			check(document.at("/components/schemas/Problem"), read(response), "erreur", problems);
		}
		else {
			var operation = operation(method, path);
			var documented = operation.path("responses").path(String.valueOf(status));
			if (documented.isMissingNode()) {
				problems.add("réponse non documentée");
			}
			else {
				check(schema(documented), read(response), "réponse", problems);
				check(schema(operation.path("requestBody")), read(request), REQUEST, problems);
			}
		}
		if (!problems.isEmpty()) {
			throw new AssertionError("%s %s → %d ne respecte pas %s : %s"
					.formatted(method, path, status, FILE, problems));
		}
	}

	/** Comme Spring, préfère {@code /companies/me} à {@code /companies/{id}}. */
	private JsonNode operation(String method, String path) {
		return document.path("paths").propertyStream()
				.filter(route -> path.matches(route.getKey().replaceAll("\\{[^}]+}", "[^/]+")))
				.filter(route -> route.getValue().has(method.toLowerCase()))
				.min(Comparator.comparingLong(route -> route.getKey().chars().filter(c -> c == '{').count()))
				.map(route -> route.getValue().path(method.toLowerCase()))
				.orElse(document.path("absent"));
	}

	private static JsonNode schema(JsonNode message) {
		return message.path("content").path("application/json").path("schema");
	}

	private static JsonNode read(byte[] body) {
		return JsonMapper.shared().readTree(body.length == 0 ? "null" : new String(body, StandardCharsets.UTF_8));
	}

	private void check(JsonNode schema, JsonNode value, String place, List<String> problems) {
		if (schema.isMissingNode()) {
			if (!value.isNull() && !place.startsWith(REQUEST)) {
				problems.add(place + " : contenu non documenté");
			}
		}
		else if (value.isNull()) {
			if (!isNullable(schema)) {
				problems.add(place + " : vide");
			}
		}
		else if (schema.has("$ref")) {
			check(document.at(schema.path("$ref").asString().substring(1)), value, place, problems);
		}
		else if (!alternatives(schema).isEmpty()) {
			check(alternatives(schema).stream().filter(type -> !types(type).contains("null")).findFirst().orElseThrow(),
					value, place, problems);
		}
		else if (!types(schema).contains(typeOf(value)) && !(value.isIntegralNumber() && types(schema).contains("number"))) {
			problems.add(place + " : " + typeOf(value) + " au lieu de " + types(schema));
		}
		else if (schema.has("enum") && schema.path("enum").valueStream().noneMatch(value::equals)) {
			problems.add(place + " : valeur inconnue " + value);
		}
		else if (value.isArray()) {
			value.forEach(item -> check(schema.path("items"), item, place + "[]", problems));
		}
		else if (value.isObject()) {
			schema.path("required").forEach(field -> {
				if (!value.has(field.asString())) {
					problems.add(place + "." + field.asString() + " : absent");
				}
			});
			value.forEachEntry((field, content) -> {
				if (schema.path("properties").has(field)) {
					check(schema.path("properties").path(field), content, place + "." + field, problems);
				}
				else if (!place.startsWith(REQUEST)) {
					problems.add(place + "." + field + " : non documenté");
				}
			});
		}
	}

	private static List<String> types(JsonNode schema) {
		var type = schema.path("type");
		return type.isString() ? List.of(type.asString()) : type.valueStream().map(JsonNode::asString).toList();
	}

	private static List<JsonNode> alternatives(JsonNode schema) {
		return schema.path(schema.has("oneOf") ? "oneOf" : "anyOf").valueStream().toList();
	}

	private static String typeOf(JsonNode value) {
		return switch (value.getNodeType()) {
			case STRING -> "string";
			case BOOLEAN -> "boolean";
			case NUMBER -> value.isIntegralNumber() ? "integer" : "number";
			case ARRAY -> "array";
			default -> "object";
		};
	}
}
