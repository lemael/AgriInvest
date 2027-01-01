package com.agriinvest.livestock;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.function.Consumer;

import com.agriinvest.livestock.domain.AnimalBatch;
import com.agriinvest.livestock.domain.MortalityRecord;
import com.agriinvest.livestock.persistence.AnimalBatchRepository;
import com.agriinvest.livestock.persistence.MortalityRecordRepository;
import com.agriinvest.shared.exception.BusinessRuleException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Déclarations de mortalité de l'entreprise connectée. */
@Service
public class MortalityService {

	private static final Sort LATEST_FIRST = Sort.by("occurredOn", "createdAt", "id").descending();

	private final MortalityRecordRepository records;
	private final AnimalBatchRepository batches;
	private final AnimalBatchService batchService;
	private final LivestockFarmService farms;

	MortalityService(MortalityRecordRepository records, AnimalBatchRepository batches, AnimalBatchService batchService,
			LivestockFarmService farms) {
		this.records = records;
		this.batches = batches;
		this.batchService = batchService;
		this.farms = farms;
	}

	@Transactional
	public MortalityRecordSummary declare(UUID accountId, UUID batchId, MortalityDeclaration declaration) {
		var batch = batchService.lock(accountId, batchId);
		AnimalBatchService.verifyDeathDate(batch.getDetails(), declaration.occurredOn());
		if (declaration.deathCount() > batchService.currentCount(batch)) {
			throw new BusinessRuleException("not-enough-animals",
					"Le nombre de morts dépasse le nombre d'animaux restants.");
		}
		return summary(records.save(new MortalityRecord(batchId, declaration)), batch);
	}

	@Transactional(readOnly = true)
	public PageResponse<MortalityRecordSummary> list(UUID accountId, UUID batchId, int page, int size) {
		var batch = batchService.load(accountId, batchId);
		return PageResponse.of(records.findByBatchId(batchId, PageRequest.of(page, size, LATEST_FIRST)),
				record -> summary(record, batch));
	}

	@Transactional
	public MortalityRecordSummary confirmCause(UUID accountId, UUID recordId, String cause) {
		return change(accountId, recordId, record -> record.confirmCause(cause));
	}

	@Transactional
	public MortalityRecordSummary cancel(UUID accountId, UUID recordId) {
		return change(accountId, recordId, MortalityRecord::cancel);
	}

	/** Le lot est bloqué avant de lire la déclaration, pour que deux changements simultanés se suivent. */
	private MortalityRecordSummary change(UUID accountId, UUID recordId, Consumer<MortalityRecord> change) {
		var batch = batches.lockOwnedByMortalityRecord(recordId, farms.companyId(accountId)).orElseThrow(
				() -> new ResourceNotFoundException("mortality-record-not-found", "Cette déclaration n'existe pas."));
		var record = records.findById(recordId).orElseThrow();
		change.accept(record);
		return summary(record, batch);
	}

	private static MortalityRecordSummary summary(MortalityRecord record, AnimalBatch batch) {
		var price = batch.getDetails().unitPurchasePrice();
		var loss = price == null ? null : price.multiply(BigDecimal.valueOf(record.getDeathCount()));
		return new MortalityRecordSummary(record.getId(), record.getBatchId(), record.getOccurredOn(),
				record.getDeathCount(), record.getPresumedCause(), record.getConfirmedCause(), loss,
				batch.getCurrency(), record.getCancelledAt());
	}
}
