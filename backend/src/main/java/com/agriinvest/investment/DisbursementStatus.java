package com.agriinvest.investment;

public enum DisbursementStatus {
	/** Attend la réponse de l'investisseur. */
	DECLARED,
	CONFIRMED,
	/** Contesté par l'investisseur, avec un motif. Il peut encore le confirmer, ou l'entreprise l'annuler. */
	DISPUTED,
	/** Annulé par l'entreprise. */
	CANCELLED
}
