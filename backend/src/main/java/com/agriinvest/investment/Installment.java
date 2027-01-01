package com.agriinvest.investment;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Échéance d'un prêt. {@code paid} est la part déjà payée par de l'argent confirmé. */
public record Installment(LocalDate dueOn, BigDecimal amount, BigDecimal paid, boolean late) {
}
