package com.agriinvest.shared.exception;

/**
 * Erreur prévue par l'application. Le code et le message sont renvoyés au client : ils ne doivent
 * contenir aucune donnée sensible.
 */
public abstract class ApplicationException extends RuntimeException {

	private final String code;

	protected ApplicationException(String code, String message) {
		super(message);
		this.code = code;
	}

	/** Identifiant stable de l'erreur, par exemple {@code company-not-found}. */
	public String code() {
		return code;
	}
}
