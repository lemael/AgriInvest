package com.agriinvest.investor.web;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.investor.SubscriptionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Nombre d'abonnés de l'entreprise connectée, sans leur identité. */
@RestController
@PreAuthorize("hasRole('COMPANY')")
class SubscriberController {

	private final SubscriptionService subscriptions;

	SubscriberController(SubscriptionService subscriptions) {
		this.subscriptions = subscriptions;
	}

	@GetMapping("/api/v1/companies/me/subscribers")
	SubscriberCount count(@AuthenticationPrincipal AccountSummary account) {
		return new SubscriberCount(subscriptions.countSubscribers(account.id()));
	}

	record SubscriberCount(long count) {
	}
}
