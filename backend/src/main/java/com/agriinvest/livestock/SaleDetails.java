package com.agriinvest.livestock;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.agriinvest.shared.number.Decimals;
import com.agriinvest.shared.text.Texts;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/** Vente saisie par l'entreprise. {@code batchId} est réservé à la vente d'animaux. */
@Embeddable
public record SaleDetails(
		@NotNull(message = "Le produit vendu est obligatoire.")
		@Enumerated(EnumType.STRING)
		SaleProduct product,

		@Nullable UUID batchId,

		@NotNull(message = "La date de vente est obligatoire.")
		@PastOrPresent(message = "La date de vente ne peut pas être dans le futur.")
		LocalDate soldOn,

		@NotNull(message = "La quantité est obligatoire.")
		@Positive(message = "La quantité doit être supérieure à zéro.")
		@Digits(integer = 10, fraction = 2, message = "La quantité accepte deux décimales au maximum.")
		BigDecimal quantity,

		@NotNull(message = "Le prix unitaire est obligatoire.")
		@Positive(message = "Le prix unitaire doit être supérieur à zéro.")
		@Digits(integer = 15, fraction = 0, message = "Le prix unitaire ne peut pas avoir de décimales.")
		BigDecimal unitPrice,

		@Size(max = 200, message = "Le nom du client est trop long.")
		@Nullable String customer) {

	public SaleDetails {
		quantity = Decimals.normalize(quantity);
		unitPrice = Decimals.normalize(unitPrice);
		customer = Texts.clean(customer);
	}

	/** Vrai si les informations remplies correspondent au produit vendu. */
	boolean hasExpectedFields() {
		return (product == SaleProduct.ANIMALS) == (batchId != null)
				&& (product == SaleProduct.MILK || Decimals.isWhole(quantity));
	}

	/** Évite que le nom du client apparaisse dans les journaux. */
	@Override
	public String toString() {
		return "SaleDetails[]";
	}
}
