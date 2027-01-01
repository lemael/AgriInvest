package com.agriinvest.investment.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.agriinvest.investment.PaymentStatus;
import com.agriinvest.shared.exception.ConflictException;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;

/**
 * Argent échangé hors de la plateforme, déclaré par l'entreprise. Confirmé par l'investisseur ou annulé
 * par l'entreprise, il ne change plus.
 */
@MappedSuperclass
public abstract class DeclaredPayment {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID requestId;

	private BigDecimal amount;

	private String currency;

	@Enumerated(EnumType.STRING)
	private PaymentStatus status;

	private Instant declaredAt;

	private Instant answeredAt;

	private String disputeReason;

	private Instant cancelledAt;

	@Version
	private long version;

	protected DeclaredPayment() {
	}

	protected DeclaredPayment(UUID requestId, BigDecimal amount, String currency) {
		this.requestId = requestId;
		this.amount = amount;
		this.currency = currency;
		this.status = PaymentStatus.DECLARED;
		this.declaredAt = Instant.now();
	}

	/** Erreur renvoyée quand le paiement ne peut plus changer. */
	protected abstract ConflictException closed();

	/** Possible aussi après une contestation. */
	public void confirm() {
		requireOpen();
		status = PaymentStatus.CONFIRMED;
		disputeReason = null;
		answeredAt = Instant.now();
	}

	/** Une nouvelle contestation remplace le motif précédent. */
	public void dispute(String reason) {
		requireOpen();
		status = PaymentStatus.DISPUTED;
		disputeReason = reason;
		answeredAt = Instant.now();
	}

	public void cancel() {
		requireOpen();
		status = PaymentStatus.CANCELLED;
		cancelledAt = Instant.now();
	}

	private void requireOpen() {
		if (status == PaymentStatus.CONFIRMED || status == PaymentStatus.CANCELLED) {
			throw closed();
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

	public PaymentStatus getStatus() {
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
