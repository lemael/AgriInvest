package com.agriinvest.project;

import java.util.UUID;

import com.agriinvest.company.CompanyReference;

/**
 * Projet financé par un investisseur, même s'il est retiré. {@code available} indique s'il est encore publié par
 * une entreprise vérifiée.
 */
public record FundedProject(UUID id, String title, boolean available, CompanyReference company) {
}
