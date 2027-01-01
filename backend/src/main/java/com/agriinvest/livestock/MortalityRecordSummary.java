package com.agriinvest.livestock;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

/**
 * Déclaration de mortalité. {@code estimatedLoss} est le prix d'achat des animaux morts, s'il est connu.
 * Une déclaration annulée a une date {@code cancelledAt} et ne compte plus.
 */
public record MortalityRecordSummary(UUID id, UUID batchId, LocalDate occurredOn, int deathCount, @Nullable String presumedCause,
		@Nullable String confirmedCause, @Nullable BigDecimal estimatedLoss, String currency, @Nullable Instant cancelledAt) {
}
