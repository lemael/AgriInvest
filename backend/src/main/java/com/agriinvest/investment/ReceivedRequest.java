package com.agriinvest.investment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

/** Demande vue par l'entreprise qui l'a reçue. */
public record ReceivedRequest(UUID id, BigDecimal amount, String currency, InvestmentRequestStatus status,
		Instant createdAt, @Nullable Instant decidedAt, @Nullable String rejectionReason, @Nullable Instant unpaidAt,
		PaymentTotals disbursements, RequestingInvestor investor) {
}
