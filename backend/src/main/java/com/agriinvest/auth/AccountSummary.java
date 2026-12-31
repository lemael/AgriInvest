package com.agriinvest.auth;

import java.util.UUID;

/** Informations d'un compte que les autres modules et l'API peuvent voir. */
public record AccountSummary(UUID id, String email, AccountRole role) {
}
