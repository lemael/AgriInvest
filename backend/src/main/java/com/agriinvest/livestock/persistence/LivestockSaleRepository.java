package com.agriinvest.livestock.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.agriinvest.livestock.domain.LivestockSale;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface LivestockSaleRepository extends JpaRepository<LivestockSale, UUID> {

	Page<LivestockSale> findByFarmId(UUID farmId, Pageable page);

	/** Bloque la vente, pour que deux annulations simultanées se suivent. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from LivestockSale s where s.id = :id "
			+ "and s.farmId in (select f.id from LivestockFarm f where f.companyId = :companyId)")
	Optional<LivestockSale> lockOwned(UUID id, UUID companyId);

	/** Animaux vendus par lot, sans les ventes annulées. Un lot sans vente est absent du résultat. */
	@Query("select s.details.batchId as batchId, sum(s.details.quantity) as sold from LivestockSale s "
			+ "where s.details.batchId in :batchIds and s.cancelledAt is null group by s.details.batchId")
	List<BatchSales> countSold(Collection<UUID> batchIds);

	@Query("select min(s.details.soldOn) from LivestockSale s where s.details.batchId = :batchId and s.cancelledAt is null")
	Optional<LocalDate> findFirstDate(UUID batchId);

	interface BatchSales {

		UUID getBatchId();

		BigDecimal getSold();
	}
}
