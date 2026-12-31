package com.agriinvest.shared.exception;

/** L'utilisateur n'a pas le droit de faire cette opération (HTTP 403). */
public class ForbiddenException extends ApplicationException {

	public ForbiddenException(String code, String message) {
		super(code, message);
	}
}
