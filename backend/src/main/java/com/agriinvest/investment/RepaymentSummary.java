package com.agriinvest.investment;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Remboursement vu par l'entreprise et par l'investisseur. */
public record RepaymentSummary(UUID id, BigDecimal amount, String currency, LocalDate repaidOn,
		PaymentStatus status, Instant declaredAt, Instant answeredAt, String disputeReason) {
}
