package com.agriinvest.company;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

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
		String subSector,

		@PastOrPresent(message = "La date de création ne peut pas être dans le futur.")
		LocalDate foundedOn,

		@Size(max = 100, message = "Le numéro d'enregistrement est trop long.")
		String registrationNumber,

		@Size(max = 100, message = "Le numéro fiscal est trop long.")
		String taxNumber,

		@NotBlank(message = "La ville est obligatoire.")
		@Size(max = 100, message = "La ville est trop longue.")
		String city,

		@NotBlank(message = "La région est obligatoire.")
		@Size(max = 100, message = "La région est trop longue.")
		String region,

		@Pattern(regexp = "\\+[1-9][0-9]{7,14}",
				message = "Le téléphone doit être au format international, sans espace : +237690000000.")
		String phone,

		@Email(message = "L'adresse e-mail est invalide.")
		@Size(max = 254, message = "L'adresse e-mail est trop longue.")
		String email,

		@Pattern(regexp = "https?://[^\\s/]\\S*", message = "Le site web doit commencer par https:// ou http://.")
		@Size(max = 500, message = "L'adresse du site web est trop longue.")
		String website,

		@Size(max = 200, message = "Le nom du responsable est trop long.")
		String managerName,

		@PositiveOrZero(message = "Le nombre d'employés ne peut pas être négatif.")
		Integer employeeCount,

		@Positive(message = "La superficie doit être supérieure à zéro.")
		@Digits(integer = 10, fraction = 2, message = "La superficie accepte deux décimales au maximum.")
		BigDecimal totalAreaHa) {

	public CompanyDetails {
		name = clean(name);
		subSector = clean(subSector);
		registrationNumber = clean(registrationNumber);
		taxNumber = clean(taxNumber);
		city = clean(city);
		region = clean(region);
		phone = clean(phone);
		email = clean(email);
		website = clean(website);
		managerName = clean(managerName);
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

	private static String clean(String text) {
		return text == null || text.isBlank() ? null : text.strip();
	}

	/** Évite que les données privées apparaissent dans les journaux. */
	@Override
	public String toString() {
		return "CompanyDetails[]";
	}
}
