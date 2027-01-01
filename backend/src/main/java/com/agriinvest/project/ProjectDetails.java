package com.agriinvest.project;

import com.agriinvest.shared.text.Texts;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Présentation d'un projet, saisie par l'entreprise. */
@Embeddable
public record ProjectDetails(
		@NotBlank(message = "Le titre est obligatoire.")
		@Size(max = 150, message = "Le titre est trop long.")
		String title,

		@NotBlank(message = "La description est obligatoire.")
		@Size(max = 5000, message = "La description est trop longue.")
		String description) {

	public ProjectDetails {
		title = Texts.clean(title);
		description = Texts.clean(description);
	}
}
