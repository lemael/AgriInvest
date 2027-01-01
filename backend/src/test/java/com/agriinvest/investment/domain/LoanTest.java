package com.agriinvest.investment.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.agriinvest.investment.Installment;
import com.agriinvest.investment.LoanStatus;
import com.agriinvest.project.Expense;
import com.agriinvest.project.FundingNeedDetails;
import com.agriinvest.project.RepaymentMode;
import org.junit.jupiter.api.Test;

class LoanTest {

	private static final LocalDate START = LocalDate.of(2027, 1, 31);

	@Test
	void theInterestAppliesToTheMoneyReallyLent() {
		var loan = loan(300_000, "10", 12, RepaymentMode.AT_END);

		assertThat(loan.getTotalToRepay()).isEqualByComparingTo("330000");
		// Arrondi au franc : 333 × 1,015 = 337,995.
		assertThat(loan(333, "1.5", 12, RepaymentMode.AT_END).getTotalToRepay()).isEqualByComparingTo("338");
	}

	@Test
	void repaysOnceAtTheEnd() {
		var schedule = loan(300_000, "10", 12, RepaymentMode.AT_END).schedule(BigDecimal.ZERO, START);

		assertThat(schedule).containsExactly(installment("2028-01-31", 330_000, 0, false));
	}

	/** Le dernier mois absorbe l'arrondi, et la date reste la fin du mois quand le 31 n'existe pas. */
	@Test
	void repaysEqualAmountsEveryMonth() {
		var schedule = loan(1_000, "0", 3, RepaymentMode.MONTHLY).schedule(BigDecimal.ZERO, START);

		assertThat(schedule).containsExactly(installment("2027-02-28", 333, 0, false),
				installment("2027-03-31", 333, 0, false), installment("2027-04-30", 334, 0, false));
	}

	/** Moins d'un franc par mois : tout est dû à la dernière échéance. */
	@Test
	void aTinyLoanHasNoEmptyInstallment() {
		assertThat(loan(2, "0", 3, RepaymentMode.MONTHLY).schedule(BigDecimal.ZERO, START))
				.containsExactly(installment("2027-04-30", 2, 0, false));
	}

	@Test
	void confirmedMoneyPaysTheOldestInstallmentsFirst() {
		var schedule = loan(1_000, "0", 3, RepaymentMode.MONTHLY).schedule(new BigDecimal(400), START);

		assertThat(schedule).extracting(Installment::paid).usingElementComparator(BigDecimal::compareTo)
				.containsExactly(new BigDecimal(333), new BigDecimal(67), BigDecimal.ZERO);
	}

	@Test
	void anInstallmentIsLateTheDayAfterItsDueDate() {
		var loan = loan(1_000, "0", 3, RepaymentMode.MONTHLY);

		assertThat(late(loan, 0, "2027-02-28")).containsExactly(false, false, false);
		assertThat(late(loan, 0, "2027-03-01")).containsExactly(true, false, false);
		assertThat(late(loan, 332, "2027-03-01")).containsExactly(true, false, false);
		assertThat(late(loan, 333, "2027-03-01")).containsExactly(false, false, false);
		assertThat(late(loan, 333, "2027-05-01")).containsExactly(false, true, true);
	}

	@Test
	void theStatusFollowsTheConfirmedMoney() {
		var loan = loan(1_000, "0", 3, RepaymentMode.MONTHLY);
		var afterTheFirstDueDate = LocalDate.of(2027, 3, 1);

		assertThat(loan.status(BigDecimal.ZERO, START)).isEqualTo(LoanStatus.ONGOING);
		assertThat(loan.status(BigDecimal.ZERO, afterTheFirstDueDate)).isEqualTo(LoanStatus.LATE);
		assertThat(loan.status(new BigDecimal(333), afterTheFirstDueDate)).isEqualTo(LoanStatus.ONGOING);
		assertThat(loan.status(new BigDecimal(1_000), afterTheFirstDueDate)).isEqualTo(LoanStatus.REPAID);
	}

	private static List<Boolean> late(Loan loan, long confirmed, String today) {
		return loan.schedule(BigDecimal.valueOf(confirmed), LocalDate.parse(today)).stream().map(Installment::late)
				.toList();
	}

	private static Installment installment(String dueOn, long amount, long paid, boolean late) {
		return new Installment(LocalDate.parse(dueOn), BigDecimal.valueOf(amount), BigDecimal.valueOf(paid), late);
	}

	private static Loan loan(long principal, String rate, int months, RepaymentMode mode) {
		var amount = BigDecimal.valueOf(principal);
		var terms = new FundingNeedDetails(amount, BigDecimal.ONE, new BigDecimal(rate), months, mode,
				List.of(new Expense("Poussins", amount)));
		return new Loan(UUID.randomUUID(), amount, "XAF", terms, START);
	}
}
