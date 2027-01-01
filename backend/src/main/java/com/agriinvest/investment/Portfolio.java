package com.agriinvest.investment;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import com.agriinvest.shared.number.Currencies;

/**
 * Totaux d'un investisseur, sur l'argent confirmé. {@code lent} contient {@code notStarted}, l'argent versé dont le
 * prêt n'a pas commencé. {@code remaining} compte les intérêts des prêts commencés.
 */
public record Portfolio(BigDecimal lent, BigDecimal notStarted, BigDecimal repaid, BigDecimal remaining,
		BigDecimal overdue, BigDecimal gain, String currency, int investmentCount, int lateLoanCount) {

	static Portfolio of(List<Investment> investments) {
		var loans = investments.stream().map(Investment::loan).filter(Objects::nonNull).toList();
		return new Portfolio(sum(investments, Investment::lent),
				sum(investments.stream().filter(investment -> investment.loan() == null).toList(), Investment::lent),
				sum(loans, loan -> loan.repayments().confirmed()), sum(loans, LoanProgress::remaining),
				sum(loans, LoanProgress::overdue), sum(loans, LoanProgress::gain), Currencies.LAUNCH,
				investments.size(), (int) loans.stream().filter(loan -> loan.status() == LoanStatus.LATE).count());
	}

	private static <T> BigDecimal sum(List<T> items, Function<T, BigDecimal> amount) {
		return items.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
	}
}
