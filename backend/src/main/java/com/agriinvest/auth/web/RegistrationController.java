package com.agriinvest.auth.web;

import com.agriinvest.auth.AccountService;
import com.agriinvest.auth.AccountSummary;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class RegistrationController {

	private final AccountService accounts;

	RegistrationController(AccountService accounts) {
		this.accounts = accounts;
	}

	@PostMapping("/api/v1/auth/register")
	@ResponseStatus(HttpStatus.CREATED)
	AccountSummary register(@Valid @RequestBody RegistrationRequest request) {
		return accounts.register(request.email(), request.password(), request.role());
	}
}
