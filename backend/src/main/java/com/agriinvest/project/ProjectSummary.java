package com.agriinvest.project;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Projet vu par l'entreprise qui le possède. */
public record ProjectSummary(UUID id, ProjectStatus status, @JsonUnwrapped ProjectDetails details, Instant publishedAt,
		Instant withdrawnAt) {
}
