package com.agriinvest.company;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

import com.agriinvest.shared.text.Texts;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * Informations saisies par l'entreprise, y compris ses données privées : ne jamais renvoyer ce type
 * à un investisseur. Un texte vide équivaut à une information absente.
 */
@Embeddable
public record CompanyDetails(
		@NotBlank(message = "Le nom est obligatoire.")
		@Size(max = 200, message = "Le nom est trop long.")
		String name,

		@NotNull(message = "La forme juridique est obligatoire.")
		@Enumerated(EnumType.STRING)
		LegalForm legalForm,

		@NotNull(message = "Le secteur d'activité est obligatoire.")
		@Enumerated(EnumType.STRING)
		Sector sector,

		@Size(max = 200, message = "Le sous-secteur est trop long.")
		@Nullable String subSector,

		@PastOrPresent(message = "La date de création ne peut pas être dans le futur.")
		@Nullable LocalDate foundedOn,

		@Size(max = 100, message = "Le numéro d'enregistrement est trop long.")
		@Nullable String registrationNumber,

		@Size(max = 100, message = "Le numéro fiscal est trop long.")
		@Nullable String taxNumber,

		@NotBlank(message = "La ville est obligatoire.")
		@Size(max = 100, message = "La ville est trop longue.")
		String city,

		@NotNull(message = "La région est obligatoire.")
		@Enumerated(EnumType.STRING)
		Region region,

		@Pattern(regexp = "\\+[1-9][0-9]{7,14}",
				message = "Le téléphone doit être au format international, sans espace : +237690000000.")
		@Nullable String phone,

		@Email(message = "L'adresse e-mail est invalide.")
		@Size(max = 254, message = "L'adresse e-mail est trop longue.")
		@Nullable String email,

		@Pattern(regexp = "https?://[^\\s/]\\S*", message = "Le site web doit commencer par https:// ou http://.")
		@Size(max = 500, message = "L'adresse du site web est trop longue.")
		@Nullable String website,

		@Size(max = 200, message = "Le nom du responsable est trop long.")
		@Nullable String managerName,

		@PositiveOrZero(message = "Le nombre d'employés ne peut pas être négatif.")
		@Nullable Integer employeeCount,

		@Positive(message = "La superficie doit être supérieure à zéro.")
		@Digits(integer = 10, fraction = 2, message = "La superficie accepte deux décimales au maximum.")
		@Nullable BigDecimal totalAreaHa) {

	public CompanyDetails {
		name = Texts.clean(name);
		subSector = Texts.clean(subSector);
		registrationNumber = Texts.clean(registrationNumber);
		taxNumber = Texts.clean(taxNumber);
		city = Texts.clean(city);
		phone = Texts.clean(phone);
		email = Texts.clean(email);
		website = Texts.clean(website);
		managerName = Texts.clean(managerName);
	}

	/** Vrai si les informations contrôlées par l'administrateur sont identiques. */
	public boolean hasSameIdentityAs(CompanyDetails other) {
		return Objects.equals(name, other.name)
				&& legalForm == other.legalForm
				&& Objects.equals(registrationNumber, other.registrationNumber)
				&& Objects.equals(taxNumber, other.taxNumber)
				&& Objects.equals(managerName, other.managerName)
				&& Objects.equals(website, other.website);
	}

	/** Évite que les données privées apparaissent dans les journaux. */
	@Override
	public String toString() {
		return "CompanyDetails[]";
	}
}
