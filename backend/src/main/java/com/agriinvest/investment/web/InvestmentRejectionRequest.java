package com.agriinvest.investment.web;

import com.agriinvest.shared.text.Texts;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record InvestmentRejectionRequest(
		@NotBlank(message = "Le motif du refus est obligatoire.")
		@Size(max = 1000, message = "Le motif du refus est trop long.")
		String reason) {

	InvestmentRejectionRequest {
		reason = Texts.clean(reason);
	}
}
