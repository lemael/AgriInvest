package com.agriinvest.company;

import java.util.UUID;

/** Nom d'une entreprise, même si elle n'est plus vérifiée. À ne montrer qu'à un compte déjà lié à elle. */
public record CompanyReference(UUID id, String name, boolean verified) {
}
