package com.agriinvest.shared.exception;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Transforme toutes les exceptions en réponses Problem Details (RFC 9457) avec un {@code code} stable. */
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler
	ProblemDetail handle(ResourceNotFoundException exception) {
		return problem(HttpStatus.NOT_FOUND, exception);
	}

	@ExceptionHandler
	ProblemDetail handle(ForbiddenException exception) {
		return problem(HttpStatus.FORBIDDEN, exception);
	}

	@ExceptionHandler
	ProblemDetail handle(ConflictException exception) {
		return problem(HttpStatus.CONFLICT, exception);
	}

	@ExceptionHandler
	ProblemDetail handle(BusinessRuleException exception) {
		return problem(HttpStatus.UNPROCESSABLE_CONTENT, exception);
	}

	@ExceptionHandler
	ProblemDetail handleUnexpected(Exception exception) {
		log.error("Erreur inattendue", exception);
		var status = HttpStatus.INTERNAL_SERVER_ERROR;
		return problem(status, defaultCode(status), "Une erreur inattendue est survenue.");
	}

	/** Ajoute le code aux erreurs détectées par Spring : URL inconnue, méthode refusée, JSON invalide... */
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		var response = super.handleExceptionInternal(exception, body, headers, status, request);
		if (response != null && response.getBody() instanceof ProblemDetail problem) {
			problem.setProperty("code", defaultCode(status));
		}
		return response;
	}

	private static ProblemDetail problem(HttpStatus status, ApplicationException exception) {
		return problem(status, exception.code(), exception.getMessage());
	}

	private static ProblemDetail problem(HttpStatus status, String code, String detail) {
		var problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setProperty("code", code);
		return problem;
	}

	/** Par exemple {@code method-not-allowed} pour 405. */
	private static String defaultCode(HttpStatusCode status) {
		var known = HttpStatus.resolve(status.value());
		return known == null ? "http-" + status.value() : known.name().toLowerCase(Locale.ROOT).replace('_', '-');
	}
}
