package com.agriinvest.company;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Profil complet, réservé à l'entreprise elle-même. */
public record CompanyProfile(UUID id, String country, VerificationStatus verificationStatus, String rejectionReason,
		@JsonUnwrapped CompanyDetails details) {
}
