package com.agriinvest.shared.number;

import java.math.BigDecimal;

public final class Decimals {

	private Decimals() {
	}

	/** Retire les zéros inutiles : 80.00 devient 80. */
	public static BigDecimal normalize(BigDecimal value) {
		if (value == null) {
			return null;
		}
		var stripped = value.stripTrailingZeros();
		return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
	}

	public static boolean isWhole(BigDecimal value) {
		return value.stripTrailingZeros().scale() <= 0;
	}
}
