package com.agriinvest.investment.persistence;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import com.agriinvest.investment.InvestmentRequestStatus;
import com.agriinvest.investment.domain.InvestmentRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvestmentRequestRepository extends JpaRepository<InvestmentRequest, UUID> {

	boolean existsByInvestorIdAndProjectIdAndStatus(UUID investorId, UUID projectId, InvestmentRequestStatus status);

	Optional<InvestmentRequest> findByIdAndInvestorId(UUID id, UUID investorId);

	Page<InvestmentRequest> findByInvestorId(UUID investorId, Pageable page);

	Optional<InvestmentRequest> findByIdAndProjectId(UUID id, UUID projectId);

	Page<InvestmentRequest> findByProjectIdAndStatusIn(UUID projectId, Collection<InvestmentRequestStatus> statuses,
			Pageable page);
}
