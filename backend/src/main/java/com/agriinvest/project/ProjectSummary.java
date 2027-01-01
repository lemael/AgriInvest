package com.agriinvest.project;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import org.jspecify.annotations.Nullable;

/** Projet vu par l'entreprise qui le possède. {@code fundingNeed} est absent tant qu'il n'est pas saisi. */
public record ProjectSummary(UUID id, ProjectStatus status, @JsonUnwrapped ProjectDetails details,
		@Nullable FundingNeedSummary fundingNeed, @Nullable Instant publishedAt, @Nullable Instant withdrawnAt) {
}
