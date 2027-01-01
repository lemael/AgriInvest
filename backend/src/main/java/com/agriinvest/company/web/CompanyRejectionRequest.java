package com.agriinvest.company.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record CompanyRejectionRequest(
		@NotNull(message = "La version du dossier est obligatoire.")
		Long version,

		@NotBlank(message = "Le motif du refus est obligatoire.")
		@Size(max = 1000, message = "Le motif du refus est trop long.")
		String reason) {
}
