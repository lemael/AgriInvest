package com.agriinvest.investment;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;

/** Somme que l'entreprise a reçue de l'investisseur, dans la devise de la demande. */
public record DisbursementDeclaration(
		@NotNull(message = "Le montant est obligatoire.")
		@Positive(message = "Le montant doit être supérieur à zéro.")
		@Digits(integer = 15, fraction = 0, message = "Le montant ne peut pas avoir de décimales.")
		BigDecimal amount,

		@NotNull(message = "La date est obligatoire.")
		@PastOrPresent(message = "La date ne peut pas être dans le futur.")
		LocalDate receivedOn) {
}
