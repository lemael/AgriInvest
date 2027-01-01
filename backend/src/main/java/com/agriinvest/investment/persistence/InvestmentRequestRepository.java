package com.agriinvest.investment.persistence;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import com.agriinvest.investment.InvestmentRequestStatus;
import com.agriinvest.investment.domain.InvestmentRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InvestmentRequestRepository extends JpaRepository<InvestmentRequest, UUID> {

	boolean existsByInvestorIdAndProjectIdAndStatus(UUID investorId, UUID projectId, InvestmentRequestStatus status);

	Optional<InvestmentRequest> findByIdAndInvestorId(UUID id, UUID investorId);

	Page<InvestmentRequest> findByInvestorId(UUID investorId, Pageable page);

	/** Demandes pour lesquelles l'investisseur a versé de l'argent, confirmé par les deux. */
	@Query("select r from InvestmentRequest r where r.investorId = :investorId "
			+ "and exists (select d.id from Disbursement d where d.requestId = r.id "
			+ "and d.status = com.agriinvest.investment.PaymentStatus.CONFIRMED)")
	Page<InvestmentRequest> findFunded(UUID investorId, Pageable page);

	Optional<InvestmentRequest> findByIdAndProjectId(UUID id, UUID projectId);

	Page<InvestmentRequest> findByProjectIdAndStatusIn(UUID projectId, Collection<InvestmentRequestStatus> statuses,
			Pageable page);
}
