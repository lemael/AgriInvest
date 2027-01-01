package com.agriinvest.livestock;

import java.util.UUID;

import com.agriinvest.company.CompanyService;
import com.agriinvest.livestock.domain.LivestockFarm;
import com.agriinvest.livestock.persistence.LivestockFarmRepository;
import com.agriinvest.shared.exception.ResourceNotFoundException;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Élevages de l'entreprise connectée. L'élevage d'une autre entreprise est traité comme s'il n'existait pas. */
@Service
public class LivestockFarmService {

	private static final Sort BY_NAME = Sort.by("name", "id");

	private final LivestockFarmRepository farms;
	private final AnimalCatalogService catalog;
	private final CompanyService companies;

	LivestockFarmService(LivestockFarmRepository farms, AnimalCatalogService catalog, CompanyService companies) {
		this.farms = farms;
		this.catalog = catalog;
		this.companies = companies;
	}

	@Transactional
	public LivestockFarmSummary create(UUID accountId, LivestockFarmDetails details) {
		var companyId = companyId(accountId);
		catalog.verify(details.speciesCodes(), details.breedCodes());
		return summary(farms.save(new LivestockFarm(companyId, details)));
	}

	@Transactional(readOnly = true)
	public PageResponse<LivestockFarmSummary> list(UUID accountId, int page, int size) {
		return PageResponse.of(farms.findByCompanyId(companyId(accountId), PageRequest.of(page, size, BY_NAME)),
				LivestockFarmService::summary);
	}

	@Transactional(readOnly = true)
	public LivestockFarmSummary find(UUID accountId, UUID farmId) {
		return summary(load(accountId, farmId));
	}

	@Transactional
	public LivestockFarmSummary update(UUID accountId, UUID farmId, LivestockFarmDetails details) {
		var farm = load(accountId, farmId);
		catalog.verify(details.speciesCodes(), details.breedCodes());
		farm.update(details);
		return summary(farm);
	}

	private LivestockFarm load(UUID accountId, UUID farmId) {
		return farms.findByIdAndCompanyId(farmId, companyId(accountId)).orElseThrow(
				() -> new ResourceNotFoundException("livestock-farm-not-found", "Cet élevage n'existe pas."));
	}

	private UUID companyId(UUID accountId) {
		return companies.findByAccount(accountId).id();
	}

	private static LivestockFarmSummary summary(LivestockFarm farm) {
		return new LivestockFarmSummary(farm.getId(), farm.getDetails());
	}
}
