package com.agriinvest.livestock;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import org.jspecify.annotations.Nullable;

/** Lot complet, réservé à l'entreprise qui le possède. {@code ageDays} est l'âge actuel, s'il est connu. */
public record AnimalBatchSummary(UUID id, UUID farmId, long currentCount, BatchStatus status, @Nullable Long ageDays,
		String currency, @JsonUnwrapped AnimalBatchDetails details) {
}
