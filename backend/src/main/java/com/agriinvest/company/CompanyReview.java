package com.agriinvest.company;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import org.jspecify.annotations.Nullable;

/** Dossier complet d'une entreprise, réservé aux administrateurs. La décision doit rappeler sa {@code version}. */
public record CompanyReview(UUID id, long version, VerificationStatus verificationStatus, @Nullable String rejectionReason,
		Instant updatedAt, String country, @JsonUnwrapped CompanyDetails details) {
}
