package com.agriinvest.project;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/**
 * Besoin de financement. {@code totalToRepay} est le montant recherché plus les intérêts.
 * {@code remainingAmount} est le montant recherché moins les demandes acceptées.
 */
public record FundingNeedSummary(@JsonUnwrapped FundingNeedDetails details, BigDecimal totalToRepay,
		BigDecimal remainingAmount, String currency) {
}
