package com.agriinvest.investment.domain;

import java.time.LocalDate;

import com.agriinvest.investment.RepaymentDeclaration;
import com.agriinvest.shared.exception.ConflictException;
import jakarta.persistence.Entity;

/** Remboursement de l'entreprise à l'investisseur. */
@Entity
public class Repayment extends DeclaredPayment {

	private LocalDate repaidOn;

	protected Repayment() {
	}

	public Repayment(Loan loan, RepaymentDeclaration declaration) {
		super(loan.getRequestId(), declaration.amount(), loan.getCurrency());
		this.repaidOn = declaration.repaidOn();
	}

	@Override
	protected ConflictException closed() {
		return new ConflictException("repayment-closed", "Ce remboursement est déjà confirmé ou annulé.");
	}

	public LocalDate getRepaidOn() {
		return repaidOn;
	}
}
