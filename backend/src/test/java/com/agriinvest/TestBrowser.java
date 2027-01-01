package com.agriinvest;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.InterceptingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * Client HTTP de test qui conserve les cookies et renvoie le jeton CSRF, comme le frontend.
 * Chaque échange est comparé à la documentation de l'API.
 */
public class TestBrowser {

	public static final String SESSION_COOKIE = "JSESSIONID";
	public static final String CSRF_COOKIE = "XSRF-TOKEN";

	static final String ADMIN_EMAIL = "admin@example.com";
	static final String PASSWORD = "un-mot-de-passe-solide";

	private static final ApiContract CONTRACT = ApiContract.load();

	private final Map<String, String> cookies = new ConcurrentHashMap<>();
	private final Map<String, String> setCookieHeaders = new ConcurrentHashMap<>();
	private final RestTestClient client;

	public TestBrowser(int port) {
		var requestFactory = new InterceptingClientHttpRequestFactory(
				new BufferingClientHttpRequestFactory(new JdkClientHttpRequestFactory()), List.of(this::exchangeCookies));
		client = RestTestClient.bindToServer(requestFactory).baseUrl("http://localhost:" + port).build();
		get("/actuator/health").expectStatus().isOk();
	}

	public RestTestClient.ResponseSpec get(String uri) {
		return client.get().uri(uri).exchange();
	}

	public RestTestClient.ResponseSpec post(String uri) {
		return client.post().uri(uri).exchange();
	}

	public RestTestClient.ResponseSpec post(String uri, Object body) {
		return client.post().uri(uri).contentType(MediaType.APPLICATION_JSON).body(body).exchange();
	}

	public RestTestClient.ResponseSpec put(String uri, Object body) {
		return client.put().uri(uri).contentType(MediaType.APPLICATION_JSON).body(body).exchange();
	}

	public RestTestClient.ResponseSpec delete(String uri) {
		return client.delete().uri(uri).exchange();
	}

	/** Crée un nouveau compte avec ce rôle et le connecte. */
	public TestBrowser signUpAs(String role) {
		var email = UUID.randomUUID() + "@example.com";
		post("/api/v1/auth/register", Map.of("email", email, "password", PASSWORD, "role", role))
				.expectStatus().isCreated();
		return login(email);
	}

	/** Connecte l'administrateur créé au démarrage de l'application. */
	public TestBrowser loginAsAdmin() {
		return login(ADMIN_EMAIL);
	}

	private TestBrowser login(String email) {
		post("/api/v1/auth/login", Map.of("email", email, "password", PASSWORD)).expectStatus().isOk();
		return this;
	}

	/** Valeur actuelle d'un cookie, ou {@code null}. */
	public String cookie(String name) {
		return cookies.get(name);
	}

	public void setCookie(String name, String value) {
		cookies.put(name, value);
	}

	public void removeCookie(String name) {
		cookies.remove(name);
	}

	/** Dernier en-tête {@code Set-Cookie} complet reçu pour ce cookie. */
	public String setCookieHeader(String name) {
		return setCookieHeaders.get(name);
	}

	private ClientHttpResponse exchangeCookies(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
			throws IOException {
		if (!cookies.isEmpty()) {
			request.getHeaders().set(HttpHeaders.COOKIE, cookies.entrySet().stream()
					.map(cookie -> cookie.getKey() + "=" + cookie.getValue()).collect(Collectors.joining("; ")));
		}
		var csrfToken = cookies.get(CSRF_COOKIE);
		if (csrfToken != null) {
			request.getHeaders().set("X-XSRF-TOKEN", csrfToken);
		}
		var response = execution.execute(request, body);
		response.getHeaders().getOrEmpty(HttpHeaders.SET_COOKIE).forEach(this::store);
		CONTRACT.verify(request.getMethod().name(), request.getURI().getPath(), body,
				response.getStatusCode().value(), response.getBody().readAllBytes());
		return response;
	}

	private void store(String header) {
		var nameAndValue = header.split(";", 2)[0].split("=", 2);
		setCookieHeaders.put(nameAndValue[0], header);
		if (nameAndValue[1].isEmpty()) {
			cookies.remove(nameAndValue[0]);
		}
		else {
			cookies.put(nameAndValue[0], nameAndValue[1]);
		}
	}
}
