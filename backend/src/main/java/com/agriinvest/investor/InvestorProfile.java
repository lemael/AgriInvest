package com.agriinvest.investor;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Profil complet, réservé à l'investisseur lui-même. */
public record InvestorProfile(UUID id, @JsonUnwrapped InvestorDetails details) {
}
