package com.agriinvest.project;

import java.util.UUID;

/** Rappel d'un projet déjà demandé. {@code available} indique s'il est encore dans le catalogue. */
public record ProjectReference(UUID id, String title, boolean available) {
}
