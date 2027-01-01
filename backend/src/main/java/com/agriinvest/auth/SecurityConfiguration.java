package com.agriinvest.auth;

import java.util.List;

import com.agriinvest.shared.documentation.ApiDocumentationConfiguration;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.servlet.HandlerExceptionResolver;

/** {@code @EnableMethodSecurity} active les {@code @PreAuthorize} des contrôleurs : sans lui, ils sont ignorés. */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
class SecurityConfiguration {

	private static final String LOGOUT = "/api/v1/auth/logout";

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, CsrfTokenRepository csrfTokens,
			SecurityContextRepository securityContexts,
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) {
		return http
				.authorizeHttpRequests(requests -> requests
						.requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
						.requestMatchers(HttpMethod.GET, "/actuator/health/**").permitAll()
						.anyRequest().authenticated())
				.csrf(csrf -> csrf.spa().csrfTokenRepository(csrfTokens))
				.securityContext(context -> context.securityContextRepository(securityContexts))
				.requestCache(RequestCacheConfigurer::disable)
				.logout(logout -> logout
						.logoutUrl(LOGOUT)
						.deleteCookies("JSESSIONID")
						.logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
				// Les refus de sécurité passent par GlobalExceptionHandler, comme les autres erreurs.
				.exceptionHandling(handling -> handling
						.authenticationEntryPoint((request, response, exception) ->
								errors.resolveException(request, response, null, exception))
						.accessDeniedHandler((request, response, exception) ->
								errors.resolveException(request, response, null, exception)))
				.build();
	}

	/** La documentation de l'API se lit sans connexion, mais seulement là où elle est activée. */
	@Bean
	@Order(Ordered.HIGHEST_PRECEDENCE)
	@ConditionalOnBooleanProperty("springdoc.api-docs.enabled")
	SecurityFilterChain apiDocumentationFilterChain(HttpSecurity http) {
		return http
				.securityMatcher("/v3/api-docs/**", "/v3/api-docs.yaml", "/swagger-ui/**", "/swagger-ui.html")
				.authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
				.build();
	}

	/** La déconnexion est traitée par Spring Security, sans contrôleur : springdoc ne la voit pas. */
	@Bean
	@ConditionalOnBooleanProperty("springdoc.api-docs.enabled")
	OpenApiCustomizer describeLogout() {
		return document -> document.path(LOGOUT, new PathItem().post(new Operation()
				.operationId("logout")
				.addTagsItem("session-controller")
				.responses(new ApiResponses()
						.addApiResponse("204", new ApiResponse().description("No Content"))
						._default(ApiDocumentationConfiguration.problemResponse()))));
	}

	/** Cookie lisible par le frontend, qui renvoie sa valeur dans l'en-tête {@code X-XSRF-TOKEN}. */
	@Bean
	CsrfTokenRepository csrfTokenRepository(@Value("${server.servlet.session.cookie.secure}") boolean secure) {
		var repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
		repository.setCookieCustomizer(cookie -> cookie.secure(secure).sameSite("Lax"));
		return repository;
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	/** À la connexion, renouvelle l'identifiant de session et le jeton CSRF : ceux d'avant ne servent plus. */
	@Bean
	SessionAuthenticationStrategy sessionAuthenticationStrategy(CsrfTokenRepository csrfTokens) {
		var renewCsrfToken = new CsrfAuthenticationStrategy(csrfTokens);
		renewCsrfToken.setRequestHandler((request, response, token) -> token.get());
		return new CompositeSessionAuthenticationStrategy(
				List.of(new ChangeSessionIdAuthenticationStrategy(), renewCsrfToken));
	}
}
