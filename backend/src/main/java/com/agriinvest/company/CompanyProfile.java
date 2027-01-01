package com.agriinvest.company;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import org.jspecify.annotations.Nullable;

/** Profil complet, réservé à l'entreprise elle-même. */
public record CompanyProfile(UUID id, String country, VerificationStatus verificationStatus, @Nullable String rejectionReason,
		@JsonUnwrapped CompanyDetails details) {
}
