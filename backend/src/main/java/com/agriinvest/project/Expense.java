package com.agriinvest.project;

import java.math.BigDecimal;

import com.agriinvest.shared.text.Texts;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Dépense prévue avec les fonds, par exemple « Poussins ». */
@Embeddable
public record Expense(
		@NotBlank(message = "Le nom de la dépense est obligatoire.")
		@Size(max = 200, message = "Le nom de la dépense est trop long.")
		String label,

		@NotNull(message = "Le montant de la dépense est obligatoire.")
		@Positive(message = "Le montant de la dépense doit être supérieur à zéro.")
		@Digits(integer = 15, fraction = 0, message = "Le montant de la dépense ne peut pas avoir de décimales.")
		BigDecimal amount) {

	public Expense {
		label = Texts.clean(label);
	}
}
