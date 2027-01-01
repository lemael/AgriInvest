package com.agriinvest.company.persistence;

import java.util.Optional;
import java.util.UUID;

import com.agriinvest.company.VerificationStatus;
import com.agriinvest.company.domain.Company;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, UUID> {

	boolean existsByAccountId(UUID accountId);

	Optional<Company> findByAccountId(UUID accountId);

	Optional<Company> findByIdAndVerificationStatus(UUID id, VerificationStatus status);

	Page<Company> findByVerificationStatus(VerificationStatus status, Pageable page);
}
