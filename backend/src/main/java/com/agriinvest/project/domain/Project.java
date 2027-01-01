package com.agriinvest.project.domain;

import java.time.Instant;
import java.util.UUID;

import com.agriinvest.project.ProjectDetails;
import com.agriinvest.project.ProjectStatus;
import com.agriinvest.shared.exception.ConflictException;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/** Brouillon, puis publié, puis retiré, sans retour en arrière. Seul un brouillon peut être modifié. */
@Entity
public class Project {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID companyId;

	@Embedded
	private ProjectDetails details;

	@Enumerated(EnumType.STRING)
	private ProjectStatus status;

	private Instant publishedAt;

	private Instant withdrawnAt;

	@Version
	private long version;

	private Instant createdAt;

	private Instant updatedAt;

	protected Project() {
	}

	public Project(UUID companyId, ProjectDetails details) {
		this.companyId = companyId;
		this.details = details;
		this.status = ProjectStatus.DRAFT;
		this.createdAt = Instant.now();
		this.updatedAt = createdAt;
	}

	public void update(ProjectDetails details) {
		requireDraft();
		this.details = details;
		this.updatedAt = Instant.now();
	}

	public void publish() {
		requireDraft();
		status = ProjectStatus.PUBLISHED;
		publishedAt = Instant.now();
		updatedAt = publishedAt;
	}

	public void withdraw() {
		if (status != ProjectStatus.PUBLISHED) {
			throw new ConflictException("project-not-published", "Seul un projet publié peut être retiré.");
		}
		status = ProjectStatus.WITHDRAWN;
		withdrawnAt = Instant.now();
		updatedAt = withdrawnAt;
	}

	private void requireDraft() {
		if (status != ProjectStatus.DRAFT) {
			throw new ConflictException("project-not-draft", "Ce projet a déjà été publié : il ne peut plus changer.");
		}
	}

	public UUID getId() {
		return id;
	}

	public ProjectDetails getDetails() {
		return details;
	}

	public ProjectStatus getStatus() {
		return status;
	}

	public Instant getPublishedAt() {
		return publishedAt;
	}

	public Instant getWithdrawnAt() {
		return withdrawnAt;
	}
}
