package com.agriinvest.project.persistence;

import java.util.Optional;
import java.util.UUID;

import com.agriinvest.project.ProjectStatus;
import com.agriinvest.project.domain.Project;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ProjectRepository extends JpaRepository<Project, UUID>, JpaSpecificationExecutor<Project> {

	Page<Project> findByCompanyId(UUID companyId, Pageable page);

	Optional<Project> findByIdAndCompanyId(UUID id, UUID companyId);

	/** Bloque le projet jusqu'à la fin de la transaction : son reste à financer ne peut pas changer entre-temps. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from Project p where p.id = :id and p.companyId = :companyId")
	Optional<Project> lockByIdAndCompanyId(UUID id, UUID companyId);

	Optional<Project> findByIdAndStatus(UUID id, ProjectStatus status);
}
