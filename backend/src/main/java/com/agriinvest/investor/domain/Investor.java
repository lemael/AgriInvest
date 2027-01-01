package com.agriinvest.investor.domain;

import java.time.Instant;
import java.util.UUID;

import com.agriinvest.investor.InvestorDetails;
import com.agriinvest.investor.InvestorType;
import com.agriinvest.shared.exception.BusinessRuleException;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Investor {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID accountId;

	@Embedded
	private InvestorDetails details;

	private Instant createdAt;

	private Instant updatedAt;

	protected Investor() {
	}

	public Investor(UUID accountId, InvestorDetails details) {
		verifyFirstName(details);
		this.accountId = accountId;
		this.details = details;
		this.createdAt = Instant.now();
		this.updatedAt = createdAt;
	}

	public void update(InvestorDetails details) {
		verifyFirstName(details);
		this.details = details;
		this.updatedAt = Instant.now();
	}

	private static void verifyFirstName(InvestorDetails details) {
		if (details.type() == InvestorType.INDIVIDUAL && details.firstName() == null) {
			throw new BusinessRuleException("first-name-required", "Le prénom est obligatoire pour un particulier.");
		}
		if (details.type() == InvestorType.ORGANIZATION && details.firstName() != null) {
			throw new BusinessRuleException("first-name-not-allowed", "Une organisation n'a pas de prénom.");
		}
	}

	public UUID getId() {
		return id;
	}

	public UUID getAccountId() {
		return accountId;
	}

	public InvestorDetails getDetails() {
		return details;
	}
}
