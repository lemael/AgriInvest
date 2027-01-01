package com.agriinvest.livestock;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import com.agriinvest.shared.text.Texts;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/** Informations d'un élevage saisies par l'entreprise. */
public record LivestockFarmDetails(
		@NotBlank(message = "Le nom est obligatoire.")
		@Size(max = 200, message = "Le nom est trop long.")
		String name,

		@NotEmpty(message = "Choisissez au moins une espèce.")
		@Size(max = 50, message = "Trop d'espèces.")
		Set<@NotBlank(message = "L'espèce est invalide.") String> speciesCodes,

		@Size(max = 100, message = "Trop de races.")
		@Nullable Set<@NotBlank(message = "La race est invalide.") String> breedCodes,

		@Nullable FarmingMode farmingMode,

		@PositiveOrZero(message = "Le nombre de bâtiments ne peut pas être négatif.")
		@Nullable Integer buildingCount,

		@Positive(message = "La superficie doit être supérieure à zéro.")
		@Digits(integer = 10, fraction = 2, message = "La superficie accepte deux décimales au maximum.")
		@Nullable BigDecimal areaHa,

		@Positive(message = "La capacité doit être supérieure à zéro.")
		@Nullable Integer animalCapacity,

		@Size(max = 200, message = "Le nom du responsable est trop long.")
		@Nullable String managerName,

		@PastOrPresent(message = "La date de démarrage ne peut pas être dans le futur.")
		@Nullable LocalDate startedOn) {

	public LivestockFarmDetails {
		name = Texts.clean(name);
		breedCodes = breedCodes == null ? Set.of() : breedCodes;
		managerName = Texts.clean(managerName);
	}

	/** Évite que le nom du responsable apparaisse dans les journaux. */
	@Override
	public String toString() {
		return "LivestockFarmDetails[]";
	}
}
