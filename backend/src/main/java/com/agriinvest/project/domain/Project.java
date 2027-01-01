package com.agriinvest.project.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.agriinvest.project.Expense;
import com.agriinvest.project.FundingNeedDetails;
import com.agriinvest.project.FundingNeedSummary;
import com.agriinvest.project.ProjectDetails;
import com.agriinvest.project.ProjectStatus;
import com.agriinvest.shared.exception.BusinessRuleException;
import com.agriinvest.shared.exception.ConflictException;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Version;

/** Brouillon, puis publié, puis retiré, sans retour en arrière. Seul un brouillon peut être modifié. */
@Entity
public class Project {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID companyId;

	@Embedded
	private ProjectDetails details;

	/** Absent tant que l'entreprise n'a pas saisi son besoin de financement. */
	@Embedded
	private LoanTerms loanTerms;

	@ElementCollection
	@CollectionTable(name = "project_expense", joinColumns = @JoinColumn(name = "project_id"))
	@OrderColumn(name = "position")
	private List<Expense> expenses = new ArrayList<>();

	/** Total des demandes acceptées, sans celles jamais versées. */
	private BigDecimal fundedAmount = BigDecimal.ZERO;

	@Enumerated(EnumType.STRING)
	private ProjectStatus status;

	private Instant publishedAt;

	private Instant withdrawnAt;

	@Version
	private long version;

	private Instant createdAt;

	private Instant updatedAt;

	protected Project() {
	}

	public Project(UUID companyId, ProjectDetails details) {
		this.companyId = companyId;
		this.details = details;
		this.status = ProjectStatus.DRAFT;
		this.createdAt = Instant.now();
		this.updatedAt = createdAt;
	}

	public void update(ProjectDetails details) {
		requireDraft();
		this.details = details;
		this.updatedAt = Instant.now();
	}

	public void setFundingNeed(FundingNeedDetails need) {
		requireDraft();
		if (need.minimumInvestment().compareTo(need.amount()) > 0) {
			throw new BusinessRuleException("minimum-above-amount",
					"Le montant minimum ne peut pas dépasser le montant recherché.");
		}
		var total = need.expenses().stream().map(Expense::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
		if (total.compareTo(need.amount()) != 0) {
			throw new BusinessRuleException("expenses-total-mismatch",
					"Le total des dépenses doit être égal au montant recherché.");
		}
		loanTerms = LoanTerms.of(need);
		expenses.clear();
		expenses.addAll(need.expenses());
		updatedAt = Instant.now();
	}

	public void publish() {
		requireDraft();
		if (loanTerms == null) {
			throw new BusinessRuleException("funding-need-missing",
					"Indiquez le besoin de financement avant de publier le projet.");
		}
		status = ProjectStatus.PUBLISHED;
		publishedAt = Instant.now();
		updatedAt = publishedAt;
	}

	public void withdraw() {
		if (status != ProjectStatus.PUBLISHED) {
			throw new ConflictException("project-not-published", "Seul un projet publié peut être retiré.");
		}
		status = ProjectStatus.WITHDRAWN;
		withdrawnAt = Instant.now();
		updatedAt = withdrawnAt;
	}

	/** Ajoute une demande acceptée. Les conditions du projet restent figées. */
	public void fund(BigDecimal amount) {
		if (status != ProjectStatus.PUBLISHED) {
			throw new ConflictException("project-not-published", "Ce projet n'est plus publié.");
		}
		if (amount.compareTo(remainingAmount()) > 0) {
			throw new BusinessRuleException("amount-above-need", "Le montant dépasse le reste à financer.");
		}
		fundedAmount = fundedAmount.add(amount);
		updatedAt = Instant.now();
	}

	/** Rend un montant accepté qui n'a jamais été versé, même si le projet est retiré. */
	public void release(BigDecimal amount) {
		fundedAmount = fundedAmount.subtract(amount);
		updatedAt = Instant.now();
	}

	private BigDecimal remainingAmount() {
		return loanTerms.amount().subtract(fundedAmount);
	}

	private void requireDraft() {
		if (status != ProjectStatus.DRAFT) {
			throw new ConflictException("project-not-draft", "Ce projet a déjà été publié : il ne peut plus changer.");
		}
	}

	public UUID getId() {
		return id;
	}

	public UUID getCompanyId() {
		return companyId;
	}

	public ProjectDetails getDetails() {
		return details;
	}

	/** {@code null} tant que le besoin de financement n'est pas saisi. */
	public FundingNeedSummary getFundingNeed() {
		if (loanTerms == null) {
			return null;
		}
		var need = new FundingNeedDetails(loanTerms.amount(), loanTerms.minimumInvestment(),
				loanTerms.interestRatePercent(), loanTerms.durationMonths(), loanTerms.repaymentMode(),
				List.copyOf(expenses));
		return new FundingNeedSummary(need, need.totalToRepay(need.amount()), remainingAmount(), loanTerms.currency());
	}

	public ProjectStatus getStatus() {
		return status;
	}

	public Instant getPublishedAt() {
		return publishedAt;
	}

	public Instant getWithdrawnAt() {
		return withdrawnAt;
	}
}
