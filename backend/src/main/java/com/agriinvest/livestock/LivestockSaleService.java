package com.agriinvest.livestock;

import java.math.BigDecimal;
import java.util.UUID;

import com.agriinvest.livestock.domain.LivestockSale;
import com.agriinvest.livestock.persistence.LivestockSaleRepository;
import com.agriinvest.shared.exception.BusinessRuleException;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Ventes des élevages de l'entreprise connectée. Seule une vente d'animaux réduit l'effectif d'un lot. */
@Service
public class LivestockSaleService {

	private static final Sort LATEST_FIRST = Sort.by("details.soldOn", "createdAt", "id").descending();

	private final LivestockSaleRepository sales;
	private final LivestockFarmService farms;
	private final AnimalBatchService batches;
	private final AnimalCatalogService catalog;

	LivestockSaleService(LivestockSaleRepository sales, LivestockFarmService farms, AnimalBatchService batches,
			AnimalCatalogService catalog) {
		this.sales = sales;
		this.farms = farms;
		this.batches = batches;
		this.catalog = catalog;
	}

	@Transactional
	public LivestockSaleSummary record(UUID accountId, UUID farmId, SaleDetails details) {
		var farm = farms.load(accountId, farmId);
		if (!details.hasExpectedFields()) {
			throw new BusinessRuleException("sale-fields-mismatch", details.product() == SaleProduct.ANIMALS
					? "Pour une vente d'animaux, indiquez le lot et un nombre entier."
					: "Pour une vente de produits, n'indiquez pas de lot. Les œufs se vendent en nombre entier.");
		}
		if (!details.product().comesFrom(catalog.farmingTypes(farm.getDetails().speciesCodes()))) {
			throw new BusinessRuleException("product-species-mismatch",
					"Les espèces de cet élevage ne donnent pas ce produit.");
		}
		if (details.product() == SaleProduct.ANIMALS) {
			verifyAnimals(accountId, farmId, details);
		}
		return summary(sales.save(new LivestockSale(farmId, details)));
	}

	@Transactional(readOnly = true)
	public PageResponse<LivestockSaleSummary> list(UUID accountId, UUID farmId, int page, int size) {
		farms.load(accountId, farmId);
		return PageResponse.of(sales.findByFarmId(farmId, PageRequest.of(page, size, LATEST_FIRST)),
				LivestockSaleService::summary);
	}

	@Transactional
	public LivestockSaleSummary cancel(UUID accountId, UUID saleId) {
		var sale = sales.lockOwned(saleId, farms.companyId(accountId)).orElseThrow(
				() -> new ResourceNotFoundException("livestock-sale-not-found", "Cette vente n'existe pas."));
		sale.cancel();
		return summary(sale);
	}

	private void verifyAnimals(UUID accountId, UUID farmId, SaleDetails details) {
		var batch = batches.lock(accountId, details.batchId());
		if (!batch.getFarmId().equals(farmId)) {
			throw AnimalBatchService.notFound();
		}
		AnimalBatchService.verifyDate(batch.getDetails(), details.soldOn());
		if (details.quantity().compareTo(BigDecimal.valueOf(batches.currentCount(batch))) > 0) {
			throw new BusinessRuleException("not-enough-animals",
					"Le nombre d'animaux vendus dépasse le nombre d'animaux restants.");
		}
	}

	private static LivestockSaleSummary summary(LivestockSale sale) {
		return new LivestockSaleSummary(sale.getId(), sale.getFarmId(), sale.getDetails(), sale.getRevenue(),
				sale.getCurrency(), sale.getCancelledAt());
	}
}
