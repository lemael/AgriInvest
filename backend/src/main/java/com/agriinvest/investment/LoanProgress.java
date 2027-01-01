package com.agriinvest.investment;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Résumé d'un prêt dans le portefeuille. {@code nextInstallment} est la première échéance pas entièrement payée,
 * même en retard, ou {@code null} si tout est remboursé.
 */
public record LoanProgress(LoanStatus status, LocalDate startedOn, BigDecimal totalToRepay, PaymentTotals repayments,
		BigDecimal remaining, BigDecimal overdue, BigDecimal gain, Installment nextInstallment) {
}
