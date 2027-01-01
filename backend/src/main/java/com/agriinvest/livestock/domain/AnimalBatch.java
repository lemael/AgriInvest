package com.agriinvest.livestock.domain;

import java.time.Instant;
import java.util.UUID;

import com.agriinvest.livestock.AnimalBatchDetails;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class AnimalBatch {

	/** Franc CFA d'Afrique centrale, seule devise de la première version. */
	private static final String LAUNCH_CURRENCY = "XAF";

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID farmId;

	@Embedded
	private AnimalBatchDetails details;

	private String currency;

	private Instant createdAt;

	private Instant updatedAt;

	protected AnimalBatch() {
	}

	public AnimalBatch(UUID farmId, AnimalBatchDetails details) {
		this.farmId = farmId;
		this.details = details;
		this.currency = LAUNCH_CURRENCY;
		this.createdAt = Instant.now();
		this.updatedAt = createdAt;
	}

	public void update(AnimalBatchDetails details) {
		this.details = details;
		this.updatedAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public UUID getFarmId() {
		return farmId;
	}

	public AnimalBatchDetails getDetails() {
		return details;
	}

	public String getCurrency() {
		return currency;
	}
}
