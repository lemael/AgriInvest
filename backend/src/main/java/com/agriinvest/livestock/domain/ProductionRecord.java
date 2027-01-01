package com.agriinvest.livestock.domain;

import java.time.Instant;
import java.util.UUID;

import com.agriinvest.livestock.ProductionDetails;
import com.agriinvest.shared.exception.ConflictException;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Production d'un lot. Elle peut être annulée, jamais effacée. */
@Entity
public class ProductionRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID batchId;

	@Embedded
	private ProductionDetails details;

	private Instant cancelledAt;

	private Instant createdAt;

	protected ProductionRecord() {
	}

	public ProductionRecord(UUID batchId, ProductionDetails details) {
		this.batchId = batchId;
		this.details = details;
		this.createdAt = Instant.now();
	}

	public void cancel() {
		if (cancelledAt != null) {
			throw new ConflictException("production-record-cancelled", "Cette production est déjà annulée.");
		}
		cancelledAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public UUID getBatchId() {
		return batchId;
	}

	public ProductionDetails getDetails() {
		return details;
	}

	public Instant getCancelledAt() {
		return cancelledAt;
	}
}
