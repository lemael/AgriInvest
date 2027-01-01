package com.agriinvest.investment;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

/** Versement vu par l'entreprise et par l'investisseur. */
public record DisbursementSummary(UUID id, BigDecimal amount, String currency, LocalDate receivedOn,
		PaymentStatus status, Instant declaredAt, @Nullable Instant answeredAt, @Nullable String disputeReason) {
}
