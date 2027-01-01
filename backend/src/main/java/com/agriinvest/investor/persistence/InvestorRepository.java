package com.agriinvest.investor.persistence;

import java.util.Optional;
import java.util.UUID;

import com.agriinvest.investor.domain.Investor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvestorRepository extends JpaRepository<Investor, UUID> {

	boolean existsByAccountId(UUID accountId);

	Optional<Investor> findByAccountId(UUID accountId);
}
