package com.agriinvest.livestock;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.agriinvest.livestock.domain.AnimalBatch;
import com.agriinvest.livestock.domain.LivestockFarm;
import com.agriinvest.livestock.persistence.AnimalBatchRepository;
import com.agriinvest.livestock.persistence.MortalityRecordRepository;
import com.agriinvest.livestock.persistence.MortalityRecordRepository.BatchDeaths;
import com.agriinvest.shared.exception.BusinessRuleException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lots d'animaux de l'entreprise connectée. L'effectif actuel est le nombre initial moins les morts déclarées. */
@Service
public class AnimalBatchService {

	private static final Sort LATEST_ARRIVAL_FIRST = Sort.by("details.arrivedOn").descending().and(Sort.by("id"));

	private final AnimalBatchRepository batches;
	private final MortalityRecordRepository mortality;
	private final LivestockFarmService farms;
	private final AnimalCatalogService catalog;
	private final Clock clock;

	AnimalBatchService(AnimalBatchRepository batches, MortalityRecordRepository mortality, LivestockFarmService farms,
			AnimalCatalogService catalog, Clock clock) {
		this.batches = batches;
		this.mortality = mortality;
		this.farms = farms;
		this.catalog = catalog;
		this.clock = clock;
	}

	@Transactional
	public AnimalBatchSummary create(UUID accountId, UUID farmId, AnimalBatchDetails details) {
		verifyAnimals(farms.load(accountId, farmId), details);
		return summary(batches.save(new AnimalBatch(farmId, details)), 0);
	}

	@Transactional(readOnly = true)
	public PageResponse<AnimalBatchSummary> list(UUID accountId, UUID farmId, int page, int size) {
		farms.load(accountId, farmId);
		var found = batches.findByFarmId(farmId, PageRequest.of(page, size, LATEST_ARRIVAL_FIRST));
		var deaths = countDeaths(found.map(AnimalBatch::getId).getContent());
		return PageResponse.of(found, batch -> summary(batch, deaths.getOrDefault(batch.getId(), 0L)));
	}

	@Transactional(readOnly = true)
	public AnimalBatchSummary find(UUID accountId, UUID batchId) {
		var batch = load(accountId, batchId);
		return summary(batch, countDeaths(batch));
	}

	@Transactional
	public AnimalBatchSummary update(UUID accountId, UUID batchId, AnimalBatchDetails details) {
		var batch = lock(accountId, batchId);
		verifyAnimals(farms.load(accountId, batch.getFarmId()), details);
		var deaths = countDeaths(batch);
		if (details.initialCount() < deaths) {
			throw new BusinessRuleException("initial-count-too-low",
					"Le nombre initial ne peut pas être inférieur au nombre de morts déclarées.");
		}
		mortality.findFirstDeath(batchId).ifPresent(firstDeath -> verifyDeathDate(details, firstDeath));
		batch.update(details);
		return summary(batch, deaths);
	}

	AnimalBatch load(UUID accountId, UUID batchId) {
		return batches.findOwned(batchId, farms.companyId(accountId)).orElseThrow(AnimalBatchService::notFound);
	}

	/** À utiliser avant toute opération qui change l'effectif, ou qui en dépend. */
	AnimalBatch lock(UUID accountId, UUID batchId) {
		return batches.lockOwned(batchId, farms.companyId(accountId)).orElseThrow(AnimalBatchService::notFound);
	}

	long currentCount(AnimalBatch batch) {
		return batch.getDetails().initialCount() - countDeaths(batch);
	}

	static void verifyDeathDate(AnimalBatchDetails batch, LocalDate occurredOn) {
		if (occurredOn.isBefore(batch.arrivedOn())) {
			throw new BusinessRuleException("death-before-arrival", "Une mort ne peut pas précéder l'arrivée du lot.");
		}
	}

	private void verifyAnimals(LivestockFarm farm, AnimalBatchDetails details) {
		catalog.verify(Set.of(details.speciesCode()),
				details.breedCode() == null ? Set.of() : Set.of(details.breedCode()));
		if (!farm.getDetails().speciesCodes().contains(details.speciesCode())) {
			throw new BusinessRuleException("species-not-in-farm",
					"Ajoutez d'abord cette espèce aux informations de l'élevage.");
		}
	}

	private long countDeaths(AnimalBatch batch) {
		return countDeaths(List.of(batch.getId())).getOrDefault(batch.getId(), 0L);
	}

	private Map<UUID, Long> countDeaths(Collection<UUID> batchIds) {
		return mortality.countDeaths(batchIds).stream()
				.collect(Collectors.toMap(BatchDeaths::getBatchId, BatchDeaths::getDeaths));
	}

	private AnimalBatchSummary summary(AnimalBatch batch, long deaths) {
		var details = batch.getDetails();
		var currentCount = details.initialCount() - deaths;
		var status = currentCount == 0 ? BatchStatus.DEAD : switch (details.stage()) {
			case GROWING -> BatchStatus.GROWING;
			case BREEDING -> BatchStatus.BREEDING;
		};
		var ageDays = details.ageAtArrivalDays() == null ? null
				: details.ageAtArrivalDays() + ChronoUnit.DAYS.between(details.arrivedOn(), LocalDate.now(clock));
		return new AnimalBatchSummary(batch.getId(), batch.getFarmId(), currentCount, status, ageDays,
				batch.getCurrency(), details);
	}

	private static ResourceNotFoundException notFound() {
		return new ResourceNotFoundException("animal-batch-not-found", "Ce lot n'existe pas.");
	}
}
