package com.agriinvest.company;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

/** Informations d'une entreprise vérifiée que les investisseurs peuvent voir (ADR-0006). */
public record VerifiedCompany(UUID id, String name, Sector sector, String city, Region region, @Nullable LocalDate foundedOn,
		@Nullable Integer employeeCount, @Nullable BigDecimal totalAreaHa, @Nullable String website) {
}
