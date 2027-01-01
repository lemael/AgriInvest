package com.agriinvest.investor;

import com.agriinvest.shared.text.Texts;
import com.agriinvest.shared.validation.CountryCode;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * Données personnelles saisies par l'investisseur. {@code name} est le nom de famille d'un particulier ou
 * la raison sociale d'une organisation. {@code firstName} est réservé aux particuliers.
 */
@Embeddable
public record InvestorDetails(
		@NotNull(message = "Le type d'investisseur est obligatoire.")
		@Enumerated(EnumType.STRING)
		InvestorType type,

		@NotBlank(message = "Le nom est obligatoire.")
		@Size(max = 200, message = "Le nom est trop long.")
		String name,

		@Size(max = 200, message = "Le prénom est trop long.")
		@Nullable String firstName,

		@NotBlank(message = "Le téléphone est obligatoire.")
		@Pattern(regexp = "\\+[1-9][0-9]{7,14}",
				message = "Le téléphone doit être au format international, sans espace : +237690000000.")
		String phone,

		@NotBlank(message = "La ville est obligatoire.")
		@Size(max = 100, message = "La ville est trop longue.")
		String city,

		@NotBlank(message = "Le pays est obligatoire.")
		@CountryCode
		String country) {

	public InvestorDetails {
		name = Texts.clean(name);
		firstName = Texts.clean(firstName);
		phone = Texts.clean(phone);
		city = Texts.clean(city);
		country = Texts.clean(country);
	}

	/** Évite que les données personnelles apparaissent dans les journaux. */
	@Override
	public String toString() {
		return "InvestorDetails[]";
	}
}
