package com.agriinvest.investment;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.agriinvest.investment.persistence.PaymentRepository.StatusTotal;

/**
 * Versements ou remboursements d'une demande, sans ceux annulés. {@code unconfirmed} réunit ceux qui attendent
 * une réponse et ceux que l'investisseur conteste.
 */
public record PaymentTotals(BigDecimal confirmed, BigDecimal unconfirmed) {

	static final PaymentTotals NONE = new PaymentTotals(BigDecimal.ZERO, BigDecimal.ZERO);

	/** Une demande sans paiement est absente du résultat. */
	static Map<UUID, PaymentTotals> byRequest(List<StatusTotal> statusTotals) {
		var totals = new HashMap<UUID, PaymentTotals>();
		for (var total : statusTotals) {
			totals.put(total.getRequestId(), totals.getOrDefault(total.getRequestId(), NONE).add(total));
		}
		return totals;
	}

	private PaymentTotals add(StatusTotal total) {
		return total.getStatus() == PaymentStatus.CONFIRMED
				? new PaymentTotals(confirmed.add(total.getAmount()), unconfirmed)
				: new PaymentTotals(confirmed, unconfirmed.add(total.getAmount()));
	}

	BigDecimal total() {
		return confirmed.add(unconfirmed);
	}
}
