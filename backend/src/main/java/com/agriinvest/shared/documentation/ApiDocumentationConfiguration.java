package com.agriinvest.shared.documentation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;

/**
 * Complète la documentation de l'API générée par springdoc. Le frontend en tire ses types :
 * un champ mal décrit ici devient une erreur chez lui.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnBooleanProperty("springdoc.api-docs.enabled")
public class ApiDocumentationConfiguration {

	private static final String PROBLEM = "Problem";
	private static final Pattern ROLE = Pattern.compile("hasRole\\('(\\w+)'\\)");

	@Bean
	OpenAPI apiDescription() {
		return new OpenAPI()
				.info(new Info().title("API AgriInvest").version("v1"))
				.servers(List.of(new Server().url("/")))
				.components(new Components()
						.addSchemas(PROBLEM, problemSchema())
						.addResponses(PROBLEM, new ApiResponse()
								.description("Erreur. « code » est stable, « detail » est le message à afficher.")
								.content(new Content().addMediaType("application/problem+json",
										new MediaType().schema(new Schema<>().$ref(PROBLEM))))));
	}

	/** Réponse d'erreur commune, produite par {@code GlobalExceptionHandler}. */
	public static ApiResponse problemResponse() {
		return new ApiResponse().$ref(PROBLEM);
	}

	/** Nom tiré du contrôleur et de la méthode : il ne change pas quand une autre route est ajoutée. */
	@Bean
	OperationCustomizer describeOperation() {
		return (operation, method) -> {
			var controller = method.getBeanType().getSimpleName().replaceFirst("Controller$", "");
			operation.setOperationId(StringUtils.uncapitalize(controller)
					+ StringUtils.capitalize(method.getMethod().getName()));
			operation.getResponses().setDefault(problemResponse());
			var role = ROLE.matcher(accessRule(method));
			if (role.find()) {
				operation.setDescription("Réservé au rôle " + role.group(1) + ".");
			}
			return operation;
		};
	}

	/** Toutes les réponses contiennent tous leurs champs : un champ sans valeur vaut {@code null}. */
	@Bean
	OpenApiCustomizer requireAllResponseFields() {
		return document -> {
			var schemas = document.getComponents().getSchemas();
			var sent = new HashSet<String>();
			document.getPaths().values().stream().flatMap(path -> path.readOperations().stream())
					.filter(operation -> operation.getRequestBody() != null)
					.flatMap(operation -> operation.getRequestBody().getContent().values().stream())
					.forEach(content -> collect(content.getSchema(), schemas, sent));
			schemas.forEach((name, schema) -> {
				if (!sent.contains(name) && !name.equals(PROBLEM) && schema.getProperties() != null) {
					schema.setRequired(new ArrayList<>(schema.getProperties().keySet()));
				}
			});
		};
	}

	private static String accessRule(HandlerMethod method) {
		var rule = AnnotatedElementUtils.findMergedAnnotation(method.getMethod(), PreAuthorize.class);
		if (rule == null) {
			rule = AnnotatedElementUtils.findMergedAnnotation(method.getBeanType(), PreAuthorize.class);
		}
		return rule == null ? "" : rule.value();
	}

	/** Ajoute à {@code names} les schémas utilisés par celui-ci, directement ou non. */
	private static void collect(Schema<?> schema, @SuppressWarnings("rawtypes") Map<String, Schema> schemas,
			Set<String> names) {
		if (schema == null) {
			return;
		}
		if (schema.get$ref() != null) {
			var name = schema.get$ref().substring(schema.get$ref().lastIndexOf('/') + 1);
			if (names.add(name)) {
				collect(schemas.get(name), schemas, names);
			}
		}
		collect(schema.getItems(), schemas, names);
		if (schema.getProperties() != null) {
			schema.getProperties().values().forEach(property -> collect(property, schemas, names));
		}
	}

	private static Schema<?> problemSchema() {
		var invalidField = new ObjectSchema()
				.addProperty("field", new StringSchema())
				.addProperty("message", new StringSchema())
				.required(List.of("field", "message"));
		return new ObjectSchema()
				.addProperty("type", new StringSchema())
				.addProperty("title", new StringSchema())
				.addProperty("status", new IntegerSchema())
				.addProperty("detail", new StringSchema())
				.addProperty("instance", new StringSchema())
				.addProperty("code", new StringSchema())
				.addProperty("errors", new ArraySchema().items(invalidField)
						.description("Champs invalides, seulement avec le code « validation-failed »."))
				.required(List.of("title", "status", "detail", "code"));
	}
}
