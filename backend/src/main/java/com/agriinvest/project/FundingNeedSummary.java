package com.agriinvest.project;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Besoin de financement. {@code totalToRepay} est le montant recherché plus les intérêts. */
public record FundingNeedSummary(@JsonUnwrapped FundingNeedDetails details, BigDecimal totalToRepay, String currency) {
}
