package com.agriinvest.shared.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(GlobalExceptionHandlerTest.FailingController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandlerTest.FailingController.class)
@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

	@Autowired
	MockMvcTester mvc;

	@Test
	void missingResourceReturns404() {
		assertProblem(get("/missing"), HttpStatus.NOT_FOUND, "company-not-found", "Entreprise introuvable.");
	}

	@Test
	void forbiddenOperationReturns403() {
		assertProblem(get("/forbidden"), HttpStatus.FORBIDDEN, "not-owner", "Cette entreprise ne vous appartient pas.");
	}

	@Test
	void brokenBusinessRuleReturns422() {
		assertProblem(get("/rule"), HttpStatus.UNPROCESSABLE_CONTENT, "amount-too-low", "Le montant est trop bas.");
	}

	@Test
	void moduleExceptionInheritsTheStatusOfItsCommonException() {
		assertProblem(get("/conflict"), HttpStatus.CONFLICT, "project-already-funded", "Ce projet est déjà financé.");
	}

	@Test
	void simultaneousModificationReturns409() {
		assertProblem(get("/stale"), HttpStatus.CONFLICT, "concurrent-modification",
				"Ces informations viennent d'être modifiées. Rechargez la page puis réessayez.");
	}

	@Test
	void unexpectedErrorIsLoggedButNeverDisclosed(CapturedOutput output) {
		var result = get("/unexpected");

		assertProblem(result, HttpStatus.INTERNAL_SERVER_ERROR, "internal-server-error", "Une erreur inattendue est survenue.");
		assertThat(result).bodyText().doesNotContain("select", "password", "IllegalStateException");
		assertThat(output).contains("IllegalStateException", "select password from users");
	}

	@Test
	void unknownUrlReturns404() {
		assertProblem(get("/nowhere"), HttpStatus.NOT_FOUND, "not-found", null);
	}

	@Test
	void unsupportedMethodReturns405() {
		assertProblem(mvc.post().uri("/missing").exchange(), HttpStatus.METHOD_NOT_ALLOWED, "method-not-allowed", null);
	}

	@Test
	void invalidPathVariableReturns400() {
		assertProblem(get("/items/abc"), HttpStatus.BAD_REQUEST, "bad-request", null);
	}

	@Test
	void malformedJsonReturns400() {
		var result = mvc.post().uri("/items").contentType(MediaType.APPLICATION_JSON).content("{").exchange();

		assertProblem(result, HttpStatus.BAD_REQUEST, "bad-request", null);
	}

	private MvcTestResult get(String uri) {
		return mvc.get().uri(uri).exchange();
	}

	private static void assertProblem(MvcTestResult result, HttpStatus status, String code, String detail) {
		assertThat(result).hasStatus(status).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(result).bodyJson().extractingPath("$.status").isEqualTo(status.value());
		assertThat(result).bodyJson().extractingPath("$.code").isEqualTo(code);
		if (detail != null) {
			assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo(detail);
		}
	}

	static class ProjectAlreadyFundedException extends ConflictException {

		ProjectAlreadyFundedException() {
			super("project-already-funded", "Ce projet est déjà financé.");
		}
	}

	record Item(String name) {
	}

	@RestController
	static class FailingController {

		@GetMapping("/missing")
		void missing() {
			throw new ResourceNotFoundException("company-not-found", "Entreprise introuvable.");
		}

		@GetMapping("/forbidden")
		void forbidden() {
			throw new ForbiddenException("not-owner", "Cette entreprise ne vous appartient pas.");
		}

		@GetMapping("/rule")
		void rule() {
			throw new BusinessRuleException("amount-too-low", "Le montant est trop bas.");
		}

		@GetMapping("/conflict")
		void conflict() {
			throw new ProjectAlreadyFundedException();
		}

		@GetMapping("/stale")
		void stale() {
			throw new OptimisticLockingFailureException("version 3");
		}

		@GetMapping("/unexpected")
		void unexpected() {
			throw new IllegalStateException("select password from users");
		}

		@GetMapping("/items/{id}")
		void item(@PathVariable long id) {
		}

		@PostMapping("/items")
		void create(@RequestBody Item item) {
		}
	}
}
