package com.agriinvest.investment;

import com.agriinvest.investor.InvestorIdentity;
import com.agriinvest.investor.InvestorType;
import org.jspecify.annotations.Nullable;

/** Investisseur vu par l'entreprise. {@code phone} et {@code email} sont absents tant qu'elle n'a pas accepté (ADR-0015). */
public record RequestingInvestor(InvestorType type, String name, @Nullable String firstName, String city, String country,
		@Nullable String phone, @Nullable String email) {

	static RequestingInvestor of(InvestorIdentity identity, InvestmentRequestStatus status) {
		var accepted = status == InvestmentRequestStatus.ACCEPTED || status == InvestmentRequestStatus.LENT;
		var details = identity.details();
		return new RequestingInvestor(details.type(), details.name(), details.firstName(), details.city(),
				details.country(), accepted ? details.phone() : null, accepted ? identity.email() : null);
	}

	/** Évite que les données personnelles apparaissent dans les journaux. */
	@Override
	public String toString() {
		return "RequestingInvestor[]";
	}
}
