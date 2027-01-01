package com.agriinvest.livestock;

/** Statut affiché d'un lot : son étape tant qu'il reste des animaux, puis la raison de sa fin. */
public enum BatchStatus {
	GROWING, BREEDING,
	/** Plus aucun animal, et au moins une partie vendue. */
	SOLD,
	DEAD
}
