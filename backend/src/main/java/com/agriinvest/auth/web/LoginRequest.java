package com.agriinvest.auth.web;

import jakarta.validation.constraints.NotBlank;

record LoginRequest(
		@NotBlank(message = "L'adresse e-mail est obligatoire.")
		String email,

		@NotBlank(message = "Le mot de passe est obligatoire.")
		String password) {

	/** Évite que l'e-mail et le mot de passe apparaissent dans les journaux. */
	@Override
	public String toString() {
		return "LoginRequest[]";
	}
}
