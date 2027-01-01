package com.agriinvest.investment.persistence;

import java.util.Optional;
import java.util.UUID;

import com.agriinvest.investment.domain.Loan;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanRepository extends JpaRepository<Loan, UUID> {

	Optional<Loan> findByRequestId(UUID requestId);
}
