package com.agriinvest.investment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.agriinvest.project.ProjectReference;
import org.jspecify.annotations.Nullable;

/** Demande vue par l'investisseur qui l'a envoyée. */
public record InvestmentRequestSummary(UUID id, BigDecimal amount, String currency, InvestmentRequestStatus status,
		Instant createdAt, @Nullable Instant cancelledAt, @Nullable Instant decidedAt, @Nullable String rejectionReason, @Nullable Instant unpaidAt,
		PaymentTotals disbursements, ProjectReference project) {
}
