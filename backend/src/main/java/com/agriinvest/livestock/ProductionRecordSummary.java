package com.agriinvest.livestock;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Une production annulée a une date {@code cancelledAt} et ne compte plus. */
public record ProductionRecordSummary(UUID id, UUID batchId, @JsonUnwrapped ProductionDetails details,
		Instant cancelledAt) {
}
