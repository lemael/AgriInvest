package com.agriinvest.investment.web;

import com.agriinvest.shared.text.Texts;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record DisputeRequest(
		@NotBlank(message = "Expliquez pourquoi vous contestez ce versement.")
		@Size(max = 1000, message = "L'explication est trop longue.")
		String reason) {

	DisputeRequest {
		reason = Texts.clean(reason);
	}
}
