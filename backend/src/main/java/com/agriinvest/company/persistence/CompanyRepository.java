package com.agriinvest.company.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.agriinvest.company.Region;
import com.agriinvest.company.Sector;
import com.agriinvest.company.VerificationStatus;
import com.agriinvest.company.domain.Company;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CompanyRepository extends JpaRepository<Company, UUID> {

	boolean existsByAccountId(UUID accountId);

	Optional<Company> findByAccountId(UUID accountId);

	Optional<Company> findByIdAndVerificationStatus(UUID id, VerificationStatus status);

	@Query("select c.id from Company c where c.verificationStatus = com.agriinvest.company.VerificationStatus.VERIFIED "
			+ "and (:sector is null or c.details.sector = :sector) and (:region is null or c.details.region = :region)")
	List<UUID> findVerifiedIds(Sector sector, Region region);

	List<Company> findByIdInAndVerificationStatus(Collection<UUID> ids, VerificationStatus status);

	Page<Company> findByVerificationStatus(VerificationStatus status, Pageable page);
}
