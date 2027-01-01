package com.agriinvest.investment;

import java.math.BigDecimal;

/**
 * Versements d'une demande, sans ceux annulés. {@code unconfirmed} réunit ceux qui attendent une réponse
 * et ceux que l'investisseur conteste.
 */
public record DisbursementTotals(BigDecimal confirmed, BigDecimal unconfirmed) {

	static final DisbursementTotals NONE = new DisbursementTotals(BigDecimal.ZERO, BigDecimal.ZERO);

	DisbursementTotals add(DisbursementStatus status, BigDecimal amount) {
		return status == DisbursementStatus.CONFIRMED ? new DisbursementTotals(confirmed.add(amount), unconfirmed)
				: new DisbursementTotals(confirmed, unconfirmed.add(amount));
	}

	BigDecimal total() {
		return confirmed.add(unconfirmed);
	}
}
