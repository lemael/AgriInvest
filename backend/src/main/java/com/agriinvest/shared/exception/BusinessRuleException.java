package com.agriinvest.shared.exception;

/** Une règle métier n'est pas respectée (HTTP 422). */
public class BusinessRuleException extends ApplicationException {

	public BusinessRuleException(String code, String message) {
		super(code, message);
	}
}
