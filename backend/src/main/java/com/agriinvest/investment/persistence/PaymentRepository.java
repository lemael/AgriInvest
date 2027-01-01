package com.agriinvest.investment.persistence;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.agriinvest.investment.PaymentStatus;
import com.agriinvest.investment.domain.DeclaredPayment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.NoRepositoryBean;

/** Requêtes communes aux versements et aux remboursements. */
@NoRepositoryBean
public interface PaymentRepository<P extends DeclaredPayment> extends JpaRepository<P, UUID> {

	Page<P> findByRequestId(UUID requestId, Pageable page);

	Optional<P> findByIdAndRequestId(UUID id, UUID requestId);

	/** Total par demande et par statut, sans les paiements annulés. */
	@Query("select p.requestId as requestId, p.status as status, sum(p.amount) as amount from #{#entityName} p "
			+ "where p.requestId in :requestIds and p.status <> com.agriinvest.investment.PaymentStatus.CANCELLED "
			+ "group by p.requestId, p.status")
	List<StatusTotal> sumByRequestAndStatus(Collection<UUID> requestIds);

	interface StatusTotal {

		UUID getRequestId();

		PaymentStatus getStatus();

		BigDecimal getAmount();
	}
}
