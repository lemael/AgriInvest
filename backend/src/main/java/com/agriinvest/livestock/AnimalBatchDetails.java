package com.agriinvest.livestock;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.agriinvest.shared.text.Texts;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/** Informations d'un lot saisies par l'entreprise. L'effectif actuel est calculé, jamais saisi. */
@Embeddable
public record AnimalBatchDetails(
		@NotBlank(message = "Le nom est obligatoire.")
		@Size(max = 100, message = "Le nom est trop long.")
		String name,

		@NotBlank(message = "L'espèce est obligatoire.")
		String speciesCode,

		@Nullable String breedCode,

		@Size(max = 200, message = "La catégorie est trop longue.")
		@Nullable String category,

		@Enumerated(EnumType.STRING)
		@Nullable AnimalSex sex,

		@NotNull(message = "L'étape est obligatoire.")
		@Enumerated(EnumType.STRING)
		BatchStage stage,

		@NotNull(message = "Le nombre initial est obligatoire.")
		@Positive(message = "Le nombre initial doit être supérieur à zéro.")
		Integer initialCount,

		@NotNull(message = "La date d'arrivée est obligatoire.")
		@PastOrPresent(message = "La date d'arrivée ne peut pas être dans le futur.")
		LocalDate arrivedOn,

		@PositiveOrZero(message = "L'âge à l'arrivée ne peut pas être négatif.")
		@Nullable Integer ageAtArrivalDays,

		@Positive(message = "Le poids moyen doit être supérieur à zéro.")
		@Digits(integer = 6, fraction = 3, message = "Le poids moyen accepte trois décimales au maximum.")
		@Nullable BigDecimal averageWeightKg,

		@Size(max = 200, message = "L'origine est trop longue.")
		@Nullable String origin,

		@PositiveOrZero(message = "Le prix d'achat ne peut pas être négatif.")
		@Digits(integer = 15, fraction = 0, message = "Le prix d'achat ne peut pas avoir de décimales.")
		@Nullable BigDecimal unitPurchasePrice) {

	public AnimalBatchDetails {
		name = Texts.clean(name);
		speciesCode = Texts.clean(speciesCode);
		breedCode = Texts.clean(breedCode);
		category = Texts.clean(category);
		origin = Texts.clean(origin);
	}
}
