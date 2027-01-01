package com.agriinvest.livestock.persistence;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import com.agriinvest.livestock.domain.ProductionRecord;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ProductionRecordRepository extends JpaRepository<ProductionRecord, UUID> {

	Page<ProductionRecord> findByBatchId(UUID batchId, Pageable page);

	/** Bloque la production, pour que deux annulations simultanées se suivent. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from ProductionRecord r where r.id = :id and r.batchId in (select b.id from AnimalBatch b where"
			+ AnimalBatchRepository.OWNED + ")")
	Optional<ProductionRecord> lockOwned(UUID id, UUID companyId);

	boolean existsByBatchIdAndCancelledAtIsNull(UUID batchId);

	@Query("select min(r.details.producedOn) from ProductionRecord r where r.batchId = :batchId and r.cancelledAt is null")
	Optional<LocalDate> findFirstDate(UUID batchId);
}
