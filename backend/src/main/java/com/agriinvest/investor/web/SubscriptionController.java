package com.agriinvest.investor.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.investor.FollowedCompany;
import com.agriinvest.investor.SubscriptionService;
import com.agriinvest.shared.pagination.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Abonnements de l'investisseur connecté. */
@RestController
@PreAuthorize("hasRole('INVESTOR')")
class SubscriptionController {

	private static final String SUBSCRIPTION = "/api/v1/companies/{companyId}/subscription";

	private final SubscriptionService subscriptions;

	SubscriptionController(SubscriptionService subscriptions) {
		this.subscriptions = subscriptions;
	}

	@PutMapping(SUBSCRIPTION)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void subscribe(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID companyId) {
		subscriptions.subscribe(account.id(), companyId);
	}

	@DeleteMapping(SUBSCRIPTION)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void unsubscribe(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID companyId) {
		subscriptions.unsubscribe(account.id(), companyId);
	}

	@GetMapping(SUBSCRIPTION)
	SubscriptionState read(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID companyId) {
		return new SubscriptionState(subscriptions.isSubscribed(account.id(), companyId));
	}

	@GetMapping("/api/v1/investors/me/subscriptions")
	PageResponse<FollowedCompany> list(@AuthenticationPrincipal AccountSummary account,
			@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return subscriptions.list(account.id(), page, size);
	}

	record SubscriptionState(boolean subscribed) {
	}
}
