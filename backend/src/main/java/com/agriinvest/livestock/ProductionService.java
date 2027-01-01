package com.agriinvest.livestock;

import java.util.Set;
import java.util.UUID;

import com.agriinvest.livestock.domain.ProductionRecord;
import com.agriinvest.livestock.persistence.ProductionRecordRepository;
import com.agriinvest.shared.exception.BusinessRuleException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Production des lots de l'entreprise connectée. Elle ne change pas leur effectif. */
@Service
public class ProductionService {

	private static final Sort LATEST_FIRST = Sort.by("details.producedOn", "createdAt", "id").descending();

	private final ProductionRecordRepository records;
	private final AnimalBatchService batches;
	private final AnimalCatalogService catalog;
	private final LivestockFarmService farms;

	ProductionService(ProductionRecordRepository records, AnimalBatchService batches, AnimalCatalogService catalog,
			LivestockFarmService farms) {
		this.records = records;
		this.batches = batches;
		this.catalog = catalog;
		this.farms = farms;
	}

	@Transactional
	public ProductionRecordSummary record(UUID accountId, UUID batchId, ProductionDetails details) {
		var batch = batches.lock(accountId, batchId).getDetails();
		verifyFields(details);
		if (!details.type().comesFrom(catalog.farmingTypes(Set.of(batch.speciesCode())))) {
			throw new BusinessRuleException("product-species-mismatch", "L'espèce de ce lot ne donne pas ce produit.");
		}
		if (details.readyCount() != null && details.readyCount() > batch.initialCount()) {
			throw new BusinessRuleException("not-enough-animals",
					"Le nombre d'animaux prêts dépasse le nombre initial du lot.");
		}
		AnimalBatchService.verifyDate(batch, details.producedOn());
		return summary(records.save(new ProductionRecord(batchId, details)));
	}

	@Transactional(readOnly = true)
	public PageResponse<ProductionRecordSummary> list(UUID accountId, UUID batchId, int page, int size) {
		batches.load(accountId, batchId);
		return PageResponse.of(records.findByBatchId(batchId, PageRequest.of(page, size, LATEST_FIRST)),
				ProductionService::summary);
	}

	@Transactional
	public ProductionRecordSummary cancel(UUID accountId, UUID recordId) {
		var record = records.lockOwned(recordId, farms.companyId(accountId)).orElseThrow(
				() -> new ResourceNotFoundException("production-record-not-found", "Cette production n'existe pas."));
		record.cancel();
		return summary(record);
	}

	private static void verifyFields(ProductionDetails details) {
		if (!details.hasExpectedFields()) {
			throw new BusinessRuleException("production-fields-mismatch", switch (details.type()) {
				case EGGS -> "Pour des œufs, indiquez seulement des quantités entières.";
				case MILK -> "Pour du lait, indiquez seulement des quantités en litres.";
				case WEIGHING -> "Pour une pesée, indiquez le poids moyen, sans quantité.";
			});
		}
		if (details.lostQuantity() != null && details.lostQuantity().compareTo(details.quantity()) > 0) {
			throw new BusinessRuleException("lost-quantity-too-high",
					"La quantité perdue ne peut pas dépasser la quantité produite.");
		}
	}

	private static ProductionRecordSummary summary(ProductionRecord record) {
		return new ProductionRecordSummary(record.getId(), record.getBatchId(), record.getDetails(),
				record.getCancelledAt());
	}
}
