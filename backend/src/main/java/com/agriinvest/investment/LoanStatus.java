package com.agriinvest.investment;

public enum LoanStatus {
	ONGOING,
	/** Au moins une échéance dépassée n'est pas entièrement payée par de l'argent confirmé. */
	LATE,
	/** Tout est remboursé et confirmé. */
	REPAID
}
