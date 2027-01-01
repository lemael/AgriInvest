package com.agriinvest.company;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Informations d'une entreprise vérifiée que les investisseurs peuvent voir (ADR-0006). */
public record VerifiedCompany(UUID id, String name, Sector sector, String city, Region region, LocalDate foundedOn,
		Integer employeeCount, BigDecimal totalAreaHa, String website) {
}
