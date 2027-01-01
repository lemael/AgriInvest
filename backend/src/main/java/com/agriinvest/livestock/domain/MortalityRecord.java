package com.agriinvest.livestock.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.agriinvest.livestock.MortalityDeclaration;
import com.agriinvest.shared.exception.ConflictException;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Déclaration de mortalité. Elle peut être annulée, jamais effacée. */
@Entity
public class MortalityRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID batchId;

	private LocalDate occurredOn;

	private int deathCount;

	private String presumedCause;

	private String confirmedCause;

	private Instant cancelledAt;

	private Instant createdAt;

	protected MortalityRecord() {
	}

	public MortalityRecord(UUID batchId, MortalityDeclaration declaration) {
		this.batchId = batchId;
		this.occurredOn = declaration.occurredOn();
		this.deathCount = declaration.deathCount();
		this.presumedCause = declaration.presumedCause();
		this.confirmedCause = declaration.confirmedCause();
		this.createdAt = Instant.now();
	}

	public void cancel() {
		requireNotCancelled();
		cancelledAt = Instant.now();
	}

	public void confirmCause(String cause) {
		requireNotCancelled();
		confirmedCause = cause;
	}

	private void requireNotCancelled() {
		if (cancelledAt != null) {
			throw new ConflictException("mortality-record-cancelled", "Cette déclaration est annulée.");
		}
	}

	public UUID getId() {
		return id;
	}

	public UUID getBatchId() {
		return batchId;
	}

	public LocalDate getOccurredOn() {
		return occurredOn;
	}

	public int getDeathCount() {
		return deathCount;
	}

	public String getPresumedCause() {
		return presumedCause;
	}

	public String getConfirmedCause() {
		return confirmedCause;
	}

	public Instant getCancelledAt() {
		return cancelledAt;
	}
}
