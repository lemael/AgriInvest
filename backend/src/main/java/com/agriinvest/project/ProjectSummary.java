package com.agriinvest.project;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Projet vu par l'entreprise qui le possède. {@code fundingNeed} est absent tant qu'il n'est pas saisi. */
public record ProjectSummary(UUID id, ProjectStatus status, @JsonUnwrapped ProjectDetails details,
		FundingNeedSummary fundingNeed, Instant publishedAt, Instant withdrawnAt) {
}
