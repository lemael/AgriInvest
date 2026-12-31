package com.agriinvest.shared.exception;

/** La ressource demandée n'existe pas (HTTP 404). */
public class ResourceNotFoundException extends ApplicationException {

	public ResourceNotFoundException(String code, String message) {
		super(code, message);
	}
}
