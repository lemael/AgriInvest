package com.agriinvest.auth.web;

import com.agriinvest.auth.AccountRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record RegistrationRequest(
		@NotBlank(message = "L'adresse e-mail est obligatoire.")
		@Email(message = "L'adresse e-mail est invalide.")
		@Size(max = 254, message = "L'adresse e-mail est trop longue.")
		String email,

		@NotBlank(message = "Le mot de passe est obligatoire.")
		@Size(min = 12, message = "Le mot de passe doit contenir au moins 12 caractères.")
		String password,

		@NotNull(message = "Le type de compte est obligatoire.")
		AccountRole role) {

	/** Évite que le mot de passe apparaisse dans les journaux. */
	@Override
	public String toString() {
		return "RegistrationRequest[role=" + role + "]";
	}
}
