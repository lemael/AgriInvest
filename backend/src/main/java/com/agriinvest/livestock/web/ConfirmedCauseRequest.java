package com.agriinvest.livestock.web;

import com.agriinvest.shared.text.Texts;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record ConfirmedCauseRequest(
		@NotBlank(message = "La cause confirmée est obligatoire.")
		@Size(max = 500, message = "La cause confirmée est trop longue.")
		String confirmedCause) {

	ConfirmedCauseRequest {
		confirmedCause = Texts.clean(confirmedCause);
	}
}
