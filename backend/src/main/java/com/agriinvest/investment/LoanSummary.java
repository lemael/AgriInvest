package com.agriinvest.investment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.agriinvest.project.RepaymentMode;

/** Prêt vu par l'entreprise et par l'investisseur. {@code remaining} ne compte que l'argent confirmé. */
public record LoanSummary(BigDecimal principal, BigDecimal interest, BigDecimal totalToRepay, String currency,
		BigDecimal interestRatePercent, int durationMonths, RepaymentMode repaymentMode, LocalDate startedOn,
		LoanStatus status, PaymentTotals repayments, BigDecimal remaining, List<Installment> installments) {
}
