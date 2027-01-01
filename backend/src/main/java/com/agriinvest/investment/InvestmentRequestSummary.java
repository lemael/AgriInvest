package com.agriinvest.investment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.agriinvest.project.ProjectReference;

/** Demande vue par l'investisseur qui l'a envoyée. */
public record InvestmentRequestSummary(UUID id, BigDecimal amount, String currency, InvestmentRequestStatus status,
		Instant createdAt, Instant cancelledAt, Instant decidedAt, String rejectionReason, Instant unpaidAt,
		DisbursementTotals disbursements, ProjectReference project) {
}
