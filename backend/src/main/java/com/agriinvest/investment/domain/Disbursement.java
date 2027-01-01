package com.agriinvest.investment.domain;

import java.time.LocalDate;

import com.agriinvest.investment.DisbursementDeclaration;
import com.agriinvest.shared.exception.ConflictException;
import jakarta.persistence.Entity;

/** Versement de l'investisseur à l'entreprise. */
@Entity
public class Disbursement extends DeclaredPayment {

	private LocalDate receivedOn;

	protected Disbursement() {
	}

	public Disbursement(InvestmentRequest request, DisbursementDeclaration declaration) {
		super(request.getId(), declaration.amount(), request.getCurrency());
		this.receivedOn = declaration.receivedOn();
	}

	@Override
	protected ConflictException closed() {
		return new ConflictException("disbursement-closed", "Ce versement est déjà confirmé ou annulé.");
	}

	public LocalDate getReceivedOn() {
		return receivedOn;
	}
}
