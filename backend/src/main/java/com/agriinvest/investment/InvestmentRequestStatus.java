package com.agriinvest.investment;

public enum InvestmentRequestStatus {
	/** Attend la réponse de l'entreprise. Ne réserve aucun montant. */
	PENDING,
	/** Annulée par l'investisseur. */
	CANCELLED,
	/** Acceptée par l'entreprise, pour son montant entier. Peut recevoir des versements. */
	ACCEPTED,
	/** Versements clôturés : l'argent confirmé est prêté, et l'entreprise le rembourse. */
	LENT,
	/** Refusée par l'entreprise, avec un motif. */
	REJECTED,
	/** Acceptée, mais jamais versée : son montant est revenu au projet. */
	UNPAID
}
