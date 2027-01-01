package com.agriinvest.investment.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.agriinvest.investment.Installment;
import com.agriinvest.investment.LoanStatus;
import com.agriinvest.project.FundingNeedDetails;
import com.agriinvest.project.RepaymentMode;
import com.agriinvest.shared.number.Decimals;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Prêt sur l'argent réellement versé, aux conditions du projet. Il ne change plus après sa création. */
@Entity
public class Loan {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID requestId;

	private BigDecimal principal;

	private BigDecimal totalToRepay;

	private String currency;

	private BigDecimal interestRatePercent;

	private int durationMonths;

	@Enumerated(EnumType.STRING)
	private RepaymentMode repaymentMode;

	private LocalDate startedOn;

	protected Loan() {
	}

	public Loan(UUID requestId, BigDecimal principal, String currency, FundingNeedDetails terms, LocalDate startedOn) {
		this.requestId = requestId;
		this.principal = principal;
		this.totalToRepay = terms.totalToRepay(principal);
		this.currency = currency;
		this.interestRatePercent = terms.interestRatePercent();
		this.durationMonths = terms.durationMonths();
		this.repaymentMode = terms.repaymentMode();
		this.startedOn = startedOn;
	}

	/** Échéances, où l'argent confirmé paie d'abord les plus anciennes. */
	public List<Installment> schedule(BigDecimal confirmed, LocalDate today) {
		var installments = new ArrayList<Installment>();
		var available = confirmed;
		for (var month = 1; month <= durationMonths; month++) {
			var amount = amountDue(month);
			if (amount.signum() > 0) {
				var dueOn = startedOn.plusMonths(month);
				var paid = available.min(amount);
				available = available.subtract(paid);
				installments.add(new Installment(dueOn, amount, paid,
						dueOn.isBefore(today) && paid.compareTo(amount) < 0));
			}
		}
		return installments;
	}

	public LoanStatus status(BigDecimal confirmed, LocalDate today) {
		if (confirmed.compareTo(totalToRepay) >= 0) {
			return LoanStatus.REPAID;
		}
		return schedule(confirmed, today).stream().anyMatch(Installment::late) ? LoanStatus.LATE : LoanStatus.ONGOING;
	}

	/** Argent des échéances dépassées que l'argent confirmé ne couvre pas. */
	public BigDecimal overdue(BigDecimal confirmed, LocalDate today) {
		return schedule(confirmed, today).stream().filter(Installment::late)
				.map(installment -> installment.amount().subtract(installment.paid()))
				.reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	/** Le remboursement rend d'abord le capital : seul le surplus est un gain. */
	public BigDecimal gain(BigDecimal confirmed) {
		return confirmed.subtract(principal).max(BigDecimal.ZERO);
	}

	/** Mensualités égales au franc près : la dernière absorbe l'arrondi. */
	private BigDecimal amountDue(int month) {
		var monthly = repaymentMode == RepaymentMode.MONTHLY
				? totalToRepay.divideToIntegralValue(BigDecimal.valueOf(durationMonths)) : BigDecimal.ZERO;
		return month < durationMonths ? monthly
				: totalToRepay.subtract(monthly.multiply(BigDecimal.valueOf(durationMonths - 1L)));
	}

	public UUID getRequestId() {
		return requestId;
	}

	public BigDecimal getPrincipal() {
		return principal;
	}

	public BigDecimal getTotalToRepay() {
		return totalToRepay;
	}

	public String getCurrency() {
		return currency;
	}

	public BigDecimal getInterestRatePercent() {
		return Decimals.normalize(interestRatePercent);
	}

	public int getDurationMonths() {
		return durationMonths;
	}

	public RepaymentMode getRepaymentMode() {
		return repaymentMode;
	}

	public LocalDate getStartedOn() {
		return startedOn;
	}
}
