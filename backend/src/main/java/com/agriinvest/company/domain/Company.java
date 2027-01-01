package com.agriinvest.company.domain;

import java.time.Instant;
import java.util.UUID;

import com.agriinvest.company.CompanyDetails;
import com.agriinvest.company.VerificationStatus;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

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

	@Enumerated(EnumType.STRING)
	private VerificationStatus verificationStatus;

	private String rejectionReason;

	private UUID decidedBy;

	private Instant decidedAt;

	@Version
	private long version;

	private Instant createdAt;

	private Instant updatedAt;

	protected Company() {
	}

	public Company(UUID accountId, CompanyDetails details) {
		this.accountId = accountId;
		this.details = details;
		this.country = LAUNCH_COUNTRY;
		this.verificationStatus = VerificationStatus.PENDING;
		this.createdAt = Instant.now();
		this.updatedAt = createdAt;
	}

	/**
	 * Un changement d'identité annule la vérification. Une entreprise refusée qui modifie son profil
	 * le soumet à nouveau.
	 */
	public void update(CompanyDetails details) {
		if (verificationStatus == VerificationStatus.REJECTED || !details.hasSameIdentityAs(this.details)) {
			verificationStatus = VerificationStatus.PENDING;
			rejectionReason = null;
		}
		this.details = details;
		this.updatedAt = Instant.now();
	}

	public void approve(UUID administratorId) {
		decide(VerificationStatus.VERIFIED, null, administratorId);
	}

	public void reject(String reason, UUID administratorId) {
		decide(VerificationStatus.REJECTED, reason, administratorId);
	}

	private void decide(VerificationStatus decision, String reason, UUID administratorId) {
		this.verificationStatus = decision;
		this.rejectionReason = reason;
		this.decidedBy = administratorId;
		this.decidedAt = Instant.now();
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

	public VerificationStatus getVerificationStatus() {
		return verificationStatus;
	}

	public String getRejectionReason() {
		return rejectionReason;
	}

	public long getVersion() {
		return version;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
