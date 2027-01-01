package com.agriinvest.company.domain;

import java.time.Instant;
import java.util.UUID;

import com.agriinvest.company.CompanyDetails;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Company {

	/** Cameroun, seul pays de la première version. */
	private static final String LAUNCH_COUNTRY = "CM";

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID accountId;

	@Embedded
	private CompanyDetails details;

	private String country;

	private Instant createdAt;

	private Instant updatedAt;

	protected Company() {
	}

	public Company(UUID accountId, CompanyDetails details) {
		this.accountId = accountId;
		this.details = details;
		this.country = LAUNCH_COUNTRY;
		this.createdAt = Instant.now();
		this.updatedAt = createdAt;
	}

	public void update(CompanyDetails details) {
		this.details = details;
		this.updatedAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public CompanyDetails getDetails() {
		return details;
	}

	public String getCountry() {
		return country;
	}
}
