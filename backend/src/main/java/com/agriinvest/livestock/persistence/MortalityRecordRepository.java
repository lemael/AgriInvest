package com.agriinvest.livestock.persistence;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.agriinvest.livestock.domain.MortalityRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MortalityRecordRepository extends JpaRepository<MortalityRecord, UUID> {

	Page<MortalityRecord> findByBatchId(UUID batchId, Pageable page);

	/** Morts par lot, sans les déclarations annulées. Un lot sans mort est absent du résultat. */
	@Query("select r.batchId as batchId, sum(r.deathCount) as deaths from MortalityRecord r "
			+ "where r.batchId in :batchIds and r.cancelledAt is null group by r.batchId")
	List<BatchDeaths> countDeaths(Collection<UUID> batchIds);

	@Query("select min(r.occurredOn) from MortalityRecord r where r.batchId = :batchId and r.cancelledAt is null")
	Optional<LocalDate> findFirstDeath(UUID batchId);

	interface BatchDeaths {

		UUID getBatchId();

		long getDeaths();
	}
}
