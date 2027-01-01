package com.agriinvest.project.domain;

import java.math.BigDecimal;

import com.agriinvest.project.FundingNeedDetails;
import com.agriinvest.project.RepaymentMode;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/** Conditions du prêt, enregistrées avec le projet. */
@Embeddable
public record LoanTerms(BigDecimal amount, BigDecimal minimumInvestment, BigDecimal interestRatePercent,
		Integer durationMonths, @Enumerated(EnumType.STRING) RepaymentMode repaymentMode, String currency) {

	/** Franc CFA d'Afrique centrale, seule devise de la première version. */
	private static final String LAUNCH_CURRENCY = "XAF";

	static LoanTerms of(FundingNeedDetails need) {
		return new LoanTerms(need.amount(), need.minimumInvestment(), need.interestRatePercent(), need.durationMonths(),
				need.repaymentMode(), LAUNCH_CURRENCY);
	}
}
