package com.agriinvest.shared.exception;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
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

	/** Deux modifications simultanées : la seconde est refusée au lieu d'écraser la première. */
	@ExceptionHandler
	ProblemDetail handle(OptimisticLockingFailureException exception) {
		return problem(HttpStatus.CONFLICT, "concurrent-modification",
				"Ces informations viennent d'être modifiées. Rechargez la page puis réessayez.");
	}

	@ExceptionHandler
	ProblemDetail handle(AuthenticationException exception) {
		return switch (exception) {
			case AuthenticationServiceException failure -> handleUnexpected(failure);
			case BadCredentialsException refused ->
				problem(HttpStatus.UNAUTHORIZED, "invalid-credentials", "Adresse e-mail ou mot de passe incorrect.");
			default -> problem(HttpStatus.UNAUTHORIZED, "not-authenticated", "Vous devez être connecté.");
		};
	}

	@ExceptionHandler
	ProblemDetail handle(AccessDeniedException exception) {
		if (exception instanceof CsrfException) {
			return problem(HttpStatus.FORBIDDEN, "invalid-csrf-token", "La page a expiré. Rechargez-la puis réessayez.");
		}
		return problem(HttpStatus.FORBIDDEN, "access-denied", "Vous n'avez pas accès à cette ressource.");
	}

	@ExceptionHandler
	ProblemDetail handleUnexpected(Exception exception) {
		log.error("Erreur inattendue", exception);
		var status = HttpStatus.INTERNAL_SERVER_ERROR;
		return problem(status, defaultCode(status), "Une erreur inattendue est survenue.");
	}

	/** Liste les champs invalides, sans jamais répéter la valeur reçue. */
	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		var problem = problem(HttpStatus.BAD_REQUEST, "validation-failed", "Certaines informations sont invalides.");
		problem.setProperty("errors", exception.getFieldErrors().stream()
				.map(error -> new InvalidField(error.getField(), message(error))).toList());
		return handleExceptionInternal(exception, problem, headers, status, request);
	}

	/** Si la valeur n'a pas pu être lue, le message de Spring la répète et cite des classes internes. */
	private static String message(FieldError error) {
		return error.isBindingFailure() ? "Cette valeur est invalide." : error.getDefaultMessage();
	}

	/** Ajoute le code aux erreurs détectées par Spring : URL inconnue, méthode refusée, JSON invalide... */
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		var response = super.handleExceptionInternal(exception, body, headers, status, request);
		if (response != null && response.getBody() instanceof ProblemDetail problem
				&& (problem.getProperties() == null || !problem.getProperties().containsKey("code"))) {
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

	private record InvalidField(String field, String message) {
	}
}
