package com.agriinvest.livestock.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

import com.agriinvest.livestock.SaleDetails;
import com.agriinvest.shared.exception.ConflictException;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Vente d'animaux ou de produits d'un élevage. Elle peut être annulée, jamais effacée. */
@Entity
public class LivestockSale {

	/** Franc CFA d'Afrique centrale, seule devise de la première version. */
	private static final String LAUNCH_CURRENCY = "XAF";

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID farmId;

	@Embedded
	private SaleDetails details;

	private String currency;

	private Instant cancelledAt;

	private Instant createdAt;

	protected LivestockSale() {
	}

	public LivestockSale(UUID farmId, SaleDetails details) {
		this.farmId = farmId;
		this.details = details;
		this.currency = LAUNCH_CURRENCY;
		this.createdAt = Instant.now();
	}

	public void cancel() {
		if (cancelledAt != null) {
			throw new ConflictException("livestock-sale-cancelled", "Cette vente est déjà annulée.");
		}
		cancelledAt = Instant.now();
	}

	/** Arrondi au franc, car le franc CFA n'a pas de décimales. */
	public BigDecimal getRevenue() {
		return details.quantity().multiply(details.unitPrice()).setScale(0, RoundingMode.HALF_UP);
	}

	public UUID getId() {
		return id;
	}

	public UUID getFarmId() {
		return farmId;
	}

	public SaleDetails getDetails() {
		return details;
	}

	public String getCurrency() {
		return currency;
	}

	public Instant getCancelledAt() {
		return cancelledAt;
	}
}
