package com.agriinvest.investment.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.agriinvest.investment.InvestmentRequestStatus;
import com.agriinvest.project.CatalogProject;
import com.agriinvest.shared.exception.BusinessRuleException;
import com.agriinvest.shared.exception.ConflictException;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/** Les conditions du prêt ne sont pas copiées : elles sont figées dans le projet publié (ADR-0010). */
@Entity
public class InvestmentRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID investorId;

	private UUID projectId;

	private BigDecimal amount;

	private String currency;

	@Enumerated(EnumType.STRING)
	private InvestmentRequestStatus status;

	private Instant cancelledAt;

	private Instant decidedAt;

	private String rejectionReason;

	private Instant unpaidAt;

	@Version
	private long version;

	private Instant createdAt;

	protected InvestmentRequest() {
	}

	public InvestmentRequest(UUID investorId, CatalogProject project, BigDecimal amount) {
		var need = project.fundingNeed();
		var remaining = need.remainingAmount();
		if (remaining.signum() == 0) {
			throw new ConflictException("project-fully-funded", "Ce projet est déjà entièrement financé.");
		}
		// Un reste inférieur au minimum peut être financé en entier.
		if (amount.compareTo(need.details().minimumInvestment().min(remaining)) < 0) {
			throw new BusinessRuleException("amount-below-minimum",
					"Le montant est inférieur au minimum demandé par l'entreprise.");
		}
		if (amount.compareTo(remaining) > 0) {
			throw new BusinessRuleException("amount-above-need", "Le montant dépasse le reste à financer.");
		}
		this.investorId = investorId;
		this.projectId = project.id();
		this.amount = amount;
		this.currency = need.currency();
		this.status = InvestmentRequestStatus.PENDING;
		this.createdAt = Instant.now();
	}

	public void cancel() {
		requirePending();
		status = InvestmentRequestStatus.CANCELLED;
		cancelledAt = Instant.now();
	}

	public void accept() {
		requirePending();
		status = InvestmentRequestStatus.ACCEPTED;
		decidedAt = Instant.now();
	}

	public void reject(String reason) {
		requirePending();
		status = InvestmentRequestStatus.REJECTED;
		rejectionReason = reason;
		decidedAt = Instant.now();
	}

	public void markUnpaid() {
		requireAccepted();
		status = InvestmentRequestStatus.UNPAID;
		unpaidAt = Instant.now();
	}

	/** Clôture les versements. */
	public void lend() {
		requireAccepted();
		status = InvestmentRequestStatus.LENT;
	}

	public void requireAccepted() {
		if (status != InvestmentRequestStatus.ACCEPTED) {
			throw new ConflictException("investment-request-not-accepted", "Cette demande n'attend pas de versement.");
		}
	}

	private void requirePending() {
		if (status != InvestmentRequestStatus.PENDING) {
			throw new ConflictException("investment-request-not-pending", "Cette demande n'est plus en attente.");
		}
	}

	public UUID getId() {
		return id;
	}

	public UUID getInvestorId() {
		return investorId;
	}

	public UUID getProjectId() {
		return projectId;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public String getCurrency() {
		return currency;
	}

	public InvestmentRequestStatus getStatus() {
		return status;
	}

	public Instant getCancelledAt() {
		return cancelledAt;
	}

	public Instant getDecidedAt() {
		return decidedAt;
	}

	public String getRejectionReason() {
		return rejectionReason;
	}

	public Instant getUnpaidAt() {
		return unpaidAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
