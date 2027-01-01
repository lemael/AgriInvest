package com.agriinvest.investment.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.agriinvest.investment.DisbursementDeclaration;
import com.agriinvest.investment.DisbursementStatus;
import com.agriinvest.shared.exception.ConflictException;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/** Versement de l'investisseur à l'entreprise. Confirmé ou annulé, il ne change plus. */
@Entity
public class Disbursement {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID requestId;

	private BigDecimal amount;

	private String currency;

	private LocalDate receivedOn;

	@Enumerated(EnumType.STRING)
	private DisbursementStatus status;

	private Instant declaredAt;

	private Instant answeredAt;

	private String disputeReason;

	private Instant cancelledAt;

	@Version
	private long version;

	protected Disbursement() {
	}

	public Disbursement(InvestmentRequest request, DisbursementDeclaration declaration) {
		this.requestId = request.getId();
		this.amount = declaration.amount();
		this.currency = request.getCurrency();
		this.receivedOn = declaration.receivedOn();
		this.status = DisbursementStatus.DECLARED;
		this.declaredAt = Instant.now();
	}

	/** Possible aussi après une contestation. */
	public void confirm() {
		requireOpen();
		status = DisbursementStatus.CONFIRMED;
		disputeReason = null;
		answeredAt = Instant.now();
	}

	/** Une nouvelle contestation remplace le motif précédent. */
	public void dispute(String reason) {
		requireOpen();
		status = DisbursementStatus.DISPUTED;
		disputeReason = reason;
		answeredAt = Instant.now();
	}

	public void cancel() {
		requireOpen();
		status = DisbursementStatus.CANCELLED;
		cancelledAt = Instant.now();
	}

	private void requireOpen() {
		if (status == DisbursementStatus.CONFIRMED || status == DisbursementStatus.CANCELLED) {
			throw new ConflictException("disbursement-closed", "Ce versement est déjà confirmé ou annulé.");
		}
	}

	public UUID getId() {
		return id;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public String getCurrency() {
		return currency;
	}

	public LocalDate getReceivedOn() {
		return receivedOn;
	}

	public DisbursementStatus getStatus() {
		return status;
	}

	public Instant getDeclaredAt() {
		return declaredAt;
	}

	public Instant getAnsweredAt() {
		return answeredAt;
	}

	public String getDisputeReason() {
		return disputeReason;
	}
}
