package com.agriinvest.project;

import java.math.BigDecimal;
import java.util.UUID;

import com.agriinvest.company.Region;
import com.agriinvest.company.Sector;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/** Filtres du catalogue. Un filtre absent ne limite rien. */
public record CatalogFilter(
		Sector sector,

		Region region,

		UUID companyId,

		@PositiveOrZero(message = "Le montant ne peut pas être négatif.")
		BigDecimal minAmount,

		@PositiveOrZero(message = "Le montant ne peut pas être négatif.")
		BigDecimal maxAmount,

		@Positive(message = "La durée doit être d'au moins un mois.")
		Integer maxDurationMonths,

		RepaymentMode repaymentMode) {
}
