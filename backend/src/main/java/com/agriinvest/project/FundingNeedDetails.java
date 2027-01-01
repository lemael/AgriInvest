package com.agriinvest.project;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.agriinvest.shared.number.Decimals;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Conditions du prêt et utilisation des fonds, saisies par l'entreprise.
 * {@code interestRatePercent} est l'intérêt total sur la durée du prêt, pas un taux annuel.
 */
public record FundingNeedDetails(
		@NotNull(message = "Le montant recherché est obligatoire.")
		@Positive(message = "Le montant recherché doit être supérieur à zéro.")
		@Digits(integer = 15, fraction = 0, message = "Le montant recherché ne peut pas avoir de décimales.")
		BigDecimal amount,

		@NotNull(message = "Le montant minimum est obligatoire.")
		@Positive(message = "Le montant minimum doit être supérieur à zéro.")
		@Digits(integer = 15, fraction = 0, message = "Le montant minimum ne peut pas avoir de décimales.")
		BigDecimal minimumInvestment,

		@NotNull(message = "Le taux d'intérêt est obligatoire.")
		@PositiveOrZero(message = "Le taux d'intérêt ne peut pas être négatif.")
		@DecimalMax(value = "100", message = "Le taux d'intérêt ne peut pas dépasser 100 %.")
		@Digits(integer = 3, fraction = 2, message = "Le taux d'intérêt accepte deux décimales au maximum.")
		BigDecimal interestRatePercent,

		@NotNull(message = "La durée est obligatoire.")
		@Positive(message = "La durée doit être d'au moins un mois.")
		@Max(value = 120, message = "La durée ne peut pas dépasser 120 mois.")
		Integer durationMonths,

		@NotNull(message = "Le mode de remboursement est obligatoire.")
		RepaymentMode repaymentMode,

		@NotEmpty(message = "Indiquez au moins une dépense.")
		@Size(max = 50, message = "Trop de dépenses.")
		List<@NotNull(message = "La dépense est invalide.") @Valid Expense> expenses) {

	public FundingNeedDetails {
		interestRatePercent = Decimals.normalize(interestRatePercent);
	}

	/** Somme prêtée plus les intérêts, arrondie au franc car le franc CFA n'a pas de décimales. */
	public BigDecimal totalToRepay(BigDecimal lent) {
		var interest = lent.multiply(interestRatePercent).movePointLeft(2);
		return lent.add(interest).setScale(0, RoundingMode.HALF_UP);
	}
}
