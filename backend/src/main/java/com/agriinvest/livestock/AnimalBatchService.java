package com.agriinvest.livestock;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.agriinvest.livestock.domain.AnimalBatch;
import com.agriinvest.livestock.domain.LivestockFarm;
import com.agriinvest.livestock.persistence.AnimalBatchRepository;
import com.agriinvest.livestock.persistence.LivestockSaleRepository;
import com.agriinvest.livestock.persistence.LivestockSaleRepository.BatchSales;
import com.agriinvest.livestock.persistence.MortalityRecordRepository;
import com.agriinvest.livestock.persistence.MortalityRecordRepository.BatchDeaths;
import com.agriinvest.livestock.persistence.ProductionRecordRepository;
import com.agriinvest.shared.exception.BusinessRuleException;
import com.agriinvest.shared.exception.ConflictException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lots d'animaux de l'entreprise connectée. L'effectif actuel est le nombre initial moins les morts et les ventes. */
@Service
public class AnimalBatchService {

	private static final Sort LATEST_ARRIVAL_FIRST = Sort.by("details.arrivedOn").descending().and(Sort.by("id"));

	private final AnimalBatchRepository batches;
	private final MortalityRecordRepository mortality;
	private final ProductionRecordRepository production;
	private final LivestockSaleRepository sales;
	private final LivestockFarmService farms;
	private final AnimalCatalogService catalog;
	private final Clock clock;

	AnimalBatchService(AnimalBatchRepository batches, MortalityRecordRepository mortality,
			ProductionRecordRepository production, LivestockSaleRepository sales, LivestockFarmService farms,
			AnimalCatalogService catalog, Clock clock) {
		this.batches = batches;
		this.mortality = mortality;
		this.production = production;
		this.sales = sales;
		this.farms = farms;
		this.catalog = catalog;
		this.clock = clock;
	}

	@Transactional
	public AnimalBatchSummary create(UUID accountId, UUID farmId, AnimalBatchDetails details) {
		verifyAnimals(farms.load(accountId, farmId), details);
		return summary(batches.save(new AnimalBatch(farmId, details)), Departures.NONE);
	}

	@Transactional(readOnly = true)
	public PageResponse<AnimalBatchSummary> list(UUID accountId, UUID farmId, int page, int size) {
		farms.load(accountId, farmId);
		var found = batches.findByFarmId(farmId, PageRequest.of(page, size, LATEST_ARRIVAL_FIRST));
		var departures = departures(found.map(AnimalBatch::getId).getContent());
		return PageResponse.of(found, batch -> summary(batch, departures.get(batch.getId())));
	}

	@Transactional(readOnly = true)
	public AnimalBatchSummary find(UUID accountId, UUID batchId) {
		var batch = load(accountId, batchId);
		return summary(batch, departures(batch));
	}

	@Transactional
	public AnimalBatchSummary update(UUID accountId, UUID batchId, AnimalBatchDetails details) {
		var batch = lock(accountId, batchId);
		verifyAnimals(farms.load(accountId, batch.getFarmId()), details);
		if (!details.speciesCode().equals(batch.getDetails().speciesCode()) && isInUse(batchId)) {
			throw new ConflictException("batch-in-use",
					"L'espèce d'un lot qui a une production ou des ventes ne peut plus changer.");
		}
		var departures = departures(batch);
		if (details.initialCount() < departures.total()) {
			throw new BusinessRuleException("initial-count-too-low",
					"Le nombre initial ne peut pas être inférieur au nombre d'animaux morts ou vendus.");
		}
		Stream.of(mortality.findFirstDate(batchId), production.findFirstDate(batchId), sales.findFirstDate(batchId))
				.flatMap(Optional::stream)
				.forEach(date -> verifyDate(details, date));
		batch.update(details);
		return summary(batch, departures);
	}

	AnimalBatch load(UUID accountId, UUID batchId) {
		return batches.findOwned(batchId, farms.companyId(accountId)).orElseThrow(AnimalBatchService::notFound);
	}

	/** À utiliser avant toute opération qui change l'effectif, ou qui en dépend. */
	AnimalBatch lock(UUID accountId, UUID batchId) {
		return batches.lockOwned(batchId, farms.companyId(accountId)).orElseThrow(AnimalBatchService::notFound);
	}

	long currentCount(AnimalBatch batch) {
		return batch.getDetails().initialCount() - departures(batch).total();
	}

	/** Rien ne peut arriver à un lot avant son arrivée. */
	static void verifyDate(AnimalBatchDetails batch, LocalDate date) {
		if (date.isBefore(batch.arrivedOn())) {
			throw new BusinessRuleException("date-before-arrival", "La date ne peut pas précéder l'arrivée du lot.");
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

	private boolean isInUse(UUID batchId) {
		return production.existsByBatchIdAndCancelledAtIsNull(batchId) || sales.findFirstDate(batchId).isPresent();
	}

	private Departures departures(AnimalBatch batch) {
		return departures(List.of(batch.getId())).get(batch.getId());
	}

	private Map<UUID, Departures> departures(Collection<UUID> batchIds) {
		var deaths = mortality.countDeaths(batchIds).stream()
				.collect(Collectors.toMap(BatchDeaths::getBatchId, BatchDeaths::getDeaths));
		var sold = sales.countSold(batchIds).stream()
				.collect(Collectors.toMap(BatchSales::getBatchId, batch -> batch.getSold().longValueExact()));
		return batchIds.stream().collect(Collectors.toMap(Function.identity(),
				id -> new Departures(deaths.getOrDefault(id, 0L), sold.getOrDefault(id, 0L))));
	}

	private AnimalBatchSummary summary(AnimalBatch batch, Departures departures) {
		var details = batch.getDetails();
		var currentCount = details.initialCount() - departures.total();
		var ageDays = details.ageAtArrivalDays() == null ? null
				: details.ageAtArrivalDays() + ChronoUnit.DAYS.between(details.arrivedOn(), LocalDate.now(clock));
		return new AnimalBatchSummary(batch.getId(), batch.getFarmId(), currentCount,
				status(details, departures), ageDays,
				batch.getCurrency(), details);
	}

	private static BatchStatus status(AnimalBatchDetails details, Departures departures) {
		if (departures.total() == details.initialCount()) {
			return departures.sold() > 0 ? BatchStatus.SOLD : BatchStatus.DEAD;
		}
		return switch (details.stage()) {
			case GROWING -> BatchStatus.GROWING;
			case BREEDING -> BatchStatus.BREEDING;
		};
	}

	static ResourceNotFoundException notFound() {
		return new ResourceNotFoundException("animal-batch-not-found", "Ce lot n'existe pas.");
	}

	/** Animaux qui ont quitté le lot. */
	private record Departures(long deaths, long sold) {

		static final Departures NONE = new Departures(0, 0);

		long total() {
			return deaths + sold;
		}
	}
}
