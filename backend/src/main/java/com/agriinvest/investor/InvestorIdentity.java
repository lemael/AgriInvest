package com.agriinvest.investor;

import java.util.UUID;

/** Profil et e-mail d'un investisseur, pour les modules qui décident ce que l'entreprise peut en voir. */
public record InvestorIdentity(UUID id, InvestorDetails details, String email) {

	/** Évite que les données personnelles apparaissent dans les journaux. */
	@Override
	public String toString() {
		return "InvestorIdentity[id=" + id + "]";
	}
}
