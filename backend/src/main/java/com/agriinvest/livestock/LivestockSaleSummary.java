package com.agriinvest.livestock;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import org.jspecify.annotations.Nullable;

/** Vente avec son chiffre d'affaires. Une vente annulée a une date {@code cancelledAt} et ne compte plus. */
public record LivestockSaleSummary(UUID id, UUID farmId, @JsonUnwrapped SaleDetails details, BigDecimal revenue,
		String currency, @Nullable Instant cancelledAt) {
}
