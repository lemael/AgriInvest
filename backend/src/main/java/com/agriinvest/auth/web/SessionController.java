package com.agriinvest.auth.web;

import java.util.List;

import com.agriinvest.auth.AccountService;
import com.agriinvest.auth.AccountSummary;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Connexion et compte connecté. La déconnexion est gérée par Spring Security. */
@RestController
class SessionController {

	private final AccountService accounts;
	private final SessionAuthenticationStrategy sessionStrategy;
	private final SecurityContextRepository securityContexts;

	SessionController(AccountService accounts, SessionAuthenticationStrategy sessionStrategy,
			SecurityContextRepository securityContexts) {
		this.accounts = accounts;
		this.sessionStrategy = sessionStrategy;
		this.securityContexts = securityContexts;
	}

	@PostMapping("/api/v1/auth/login")
	AccountSummary login(@Valid @RequestBody LoginRequest login, HttpServletRequest request,
			HttpServletResponse response) {
		var account = accounts.authenticate(login.email(), login.password());
		var authentication = UsernamePasswordAuthenticationToken.authenticated(account, null,
				List.of(new SimpleGrantedAuthority("ROLE_" + account.role())));

		sessionStrategy.onAuthentication(authentication, request, response);
		var context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContexts.saveContext(context, request, response);
		return account;
	}

	@GetMapping("/api/v1/auth/me")
	AccountSummary me(@AuthenticationPrincipal AccountSummary account) {
		return account;
	}
}
