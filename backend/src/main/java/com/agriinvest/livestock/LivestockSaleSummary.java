package com.agriinvest.livestock;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Vente avec son chiffre d'affaires. Une vente annulée a une date {@code cancelledAt} et ne compte plus. */
public record LivestockSaleSummary(UUID id, UUID farmId, @JsonUnwrapped SaleDetails details, BigDecimal revenue,
		String currency, Instant cancelledAt) {
}
