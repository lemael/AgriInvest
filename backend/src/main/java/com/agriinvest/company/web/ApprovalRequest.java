package com.agriinvest.company.web;

import jakarta.validation.constraints.NotNull;

record ApprovalRequest(
		@NotNull(message = "La version du dossier est obligatoire.")
		Long version) {
}
