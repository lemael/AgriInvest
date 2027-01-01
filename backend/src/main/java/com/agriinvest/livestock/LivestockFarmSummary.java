package com.agriinvest.livestock;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Élevage complet, réservé à l'entreprise qui le possède. */
public record LivestockFarmSummary(UUID id, @JsonUnwrapped LivestockFarmDetails details) {
}
