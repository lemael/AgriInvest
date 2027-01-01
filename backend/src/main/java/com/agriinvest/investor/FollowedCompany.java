package com.agriinvest.investor;

import java.time.Instant;

import com.agriinvest.company.VerifiedCompany;

/** Entreprise suivie par un investisseur, avec ses informations publiques. */
public record FollowedCompany(Instant subscribedAt, VerifiedCompany company) {
}
