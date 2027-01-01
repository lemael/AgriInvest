package com.agriinvest.livestock.persistence;

import java.util.Optional;
import java.util.UUID;

import com.agriinvest.livestock.domain.LivestockFarm;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LivestockFarmRepository extends JpaRepository<LivestockFarm, UUID> {

	Page<LivestockFarm> findByCompanyId(UUID companyId, Pageable page);

	Optional<LivestockFarm> findByIdAndCompanyId(UUID id, UUID companyId);
}
