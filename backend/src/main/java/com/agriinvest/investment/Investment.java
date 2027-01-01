package com.agriinvest.investment;

import java.math.BigDecimal;
import java.util.UUID;

import com.agriinvest.project.FundedProject;

/**
 * Argent confirmé d'une demande. {@code loan} est {@code null} tant que l'entreprise n'a pas clôturé les versements.
 */
public record Investment(UUID requestId, FundedProject project, BigDecimal lent, String currency, LoanProgress loan) {
}
