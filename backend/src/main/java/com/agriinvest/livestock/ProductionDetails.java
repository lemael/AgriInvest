package com.agriinvest.livestock;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.agriinvest.shared.number.Decimals;
import com.agriinvest.shared.text.Texts;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * Production d'un lot. Œufs et lait : {@code quantity}, dont {@code lostQuantity} perdus ou cassés.
 * Pesée : {@code averageWeightKg} et {@code readyCount}.
 */
@Embeddable
public record ProductionDetails(
		@NotNull(message = "Le type de production est obligatoire.")
		@Enumerated(EnumType.STRING)
		ProductionType type,

		@NotNull(message = "La date est obligatoire.")
		@PastOrPresent(message = "La date ne peut pas être dans le futur.")
		LocalDate producedOn,

		@Positive(message = "La quantité doit être supérieure à zéro.")
		@Digits(integer = 10, fraction = 2, message = "La quantité accepte deux décimales au maximum.")
		@Nullable BigDecimal quantity,

		@PositiveOrZero(message = "La quantité perdue ne peut pas être négative.")
		@Digits(integer = 10, fraction = 2, message = "La quantité perdue accepte deux décimales au maximum.")
		@Nullable BigDecimal lostQuantity,

		@Positive(message = "Le poids moyen doit être supérieur à zéro.")
		@Digits(integer = 6, fraction = 3, message = "Le poids moyen accepte trois décimales au maximum.")
		@Nullable BigDecimal averageWeightKg,

		@PositiveOrZero(message = "Le nombre d'animaux prêts ne peut pas être négatif.")
		@Nullable Integer readyCount,

		@Size(max = 200, message = "La qualité est trop longue.")
		@Nullable String quality) {

	public ProductionDetails {
		quantity = Decimals.normalize(quantity);
		lostQuantity = Decimals.normalize(lostQuantity);
		averageWeightKg = Decimals.normalize(averageWeightKg);
		quality = Texts.clean(quality);
	}

	/** Vrai si les informations remplies correspondent au type de production. */
	boolean hasExpectedFields() {
		return switch (type) {
			case EGGS -> isQuantityOnly() && Decimals.isWhole(quantity)
					&& (lostQuantity == null || Decimals.isWhole(lostQuantity));
			case MILK -> isQuantityOnly();
			case WEIGHING -> averageWeightKg != null && quantity == null && lostQuantity == null;
		};
	}

	private boolean isQuantityOnly() {
		return quantity != null && averageWeightKg == null && readyCount == null;
	}
}
