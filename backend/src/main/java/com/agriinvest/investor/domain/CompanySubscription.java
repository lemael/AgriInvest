package com.agriinvest.investor.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Abonnement d'un compte investisseur à une entreprise. */
@Entity
public class CompanySubscription {

	@Id
	private UUID id;

	private UUID accountId;

	private UUID companyId;

	private Instant createdAt;

	protected CompanySubscription() {
	}

	public UUID getCompanyId() {
		return companyId;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
