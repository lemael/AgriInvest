package com.agriinvest.shared.exception;

/** L'opération est incompatible avec l'état actuel de la ressource (HTTP 409). */
public class ConflictException extends ApplicationException {

	public ConflictException(String code, String message) {
		super(code, message);
	}
}
