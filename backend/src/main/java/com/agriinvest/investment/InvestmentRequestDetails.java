package com.agriinvest.investment;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Montant que l'investisseur propose de prêter, dans la devise du projet. */
public record InvestmentRequestDetails(
		@NotNull(message = "Le montant est obligatoire.")
		@Positive(message = "Le montant doit être supérieur à zéro.")
		@Digits(integer = 15, fraction = 0, message = "Le montant ne peut pas avoir de décimales.")
		BigDecimal amount) {
}
