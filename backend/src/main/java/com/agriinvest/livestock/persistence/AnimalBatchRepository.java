package com.agriinvest.livestock.persistence;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import com.agriinvest.livestock.domain.AnimalBatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AnimalBatchRepository extends JpaRepository<AnimalBatch, UUID> {

	String OWNED = " b.farmId in (select f.id from LivestockFarm f where f.companyId = :companyId)";

	Page<AnimalBatch> findByFarmId(UUID farmId, Pageable page);

	@Query("select b from AnimalBatch b where b.id = :id and" + OWNED)
	Optional<AnimalBatch> findOwned(UUID id, UUID companyId);

	/** Bloque le lot jusqu'à la fin de la transaction : son effectif ne peut pas changer entre-temps. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select b from AnimalBatch b where b.id = :id and" + OWNED)
	Optional<AnimalBatch> lockOwned(UUID id, UUID companyId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select b from AnimalBatch b where b.id = (select r.batchId from MortalityRecord r where r.id = :recordId) and"
			+ OWNED)
	Optional<AnimalBatch> lockOwnedByMortalityRecord(UUID recordId, UUID companyId);

	@Query("select count(b) > 0 from AnimalBatch b where b.farmId = :farmId and b.details.speciesCode not in :speciesCodes")
	boolean existsWithOtherSpecies(UUID farmId, Collection<String> speciesCodes);
}
