package com.agriinvest.investment.persistence;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.agriinvest.investment.DisbursementStatus;
import com.agriinvest.investment.domain.Disbursement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DisbursementRepository extends JpaRepository<Disbursement, UUID> {

	Page<Disbursement> findByRequestId(UUID requestId, Pageable page);

	Optional<Disbursement> findByIdAndRequestId(UUID id, UUID requestId);

	/** Total par demande et par statut, sans les versements annulés. */
	@Query("select d.requestId as requestId, d.status as status, sum(d.amount) as amount from Disbursement d "
			+ "where d.requestId in :requestIds and d.status <> com.agriinvest.investment.DisbursementStatus.CANCELLED "
			+ "group by d.requestId, d.status")
	List<StatusTotal> sumByRequestAndStatus(Collection<UUID> requestIds);

	interface StatusTotal {

		UUID getRequestId();

		DisbursementStatus getStatus();

		BigDecimal getAmount();
	}
}
