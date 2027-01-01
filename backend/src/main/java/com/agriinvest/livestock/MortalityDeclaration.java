package com.agriinvest.livestock;

import java.time.LocalDate;

import com.agriinvest.shared.text.Texts;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

public record MortalityDeclaration(
		@NotNull(message = "La date est obligatoire.")
		@PastOrPresent(message = "La date ne peut pas être dans le futur.")
		LocalDate occurredOn,

		@NotNull(message = "Le nombre de morts est obligatoire.")
		@Positive(message = "Le nombre de morts doit être supérieur à zéro.")
		Integer deathCount,

		@Size(max = 500, message = "La cause présumée est trop longue.")
		@Nullable String presumedCause,

		@Size(max = 500, message = "La cause confirmée est trop longue.")
		@Nullable String confirmedCause) {

	public MortalityDeclaration {
		presumedCause = Texts.clean(presumedCause);
		confirmedCause = Texts.clean(confirmedCause);
	}
}
