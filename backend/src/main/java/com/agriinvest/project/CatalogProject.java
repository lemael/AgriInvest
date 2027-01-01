package com.agriinvest.project;

import java.time.Instant;
import java.util.UUID;

import com.agriinvest.company.VerifiedCompany;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Projet publié, vu par un investisseur, avec les informations publiques de l'entreprise. */
public record CatalogProject(UUID id, @JsonUnwrapped ProjectDetails details, FundingNeedSummary fundingNeed,
		Instant publishedAt, VerifiedCompany company) {
}
