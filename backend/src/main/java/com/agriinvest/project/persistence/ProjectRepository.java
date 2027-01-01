package com.agriinvest.project.persistence;

import java.util.Optional;
import java.util.UUID;

import com.agriinvest.project.domain.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

	Page<Project> findByCompanyId(UUID companyId, Pageable page);

	Optional<Project> findByIdAndCompanyId(UUID id, UUID companyId);
}
