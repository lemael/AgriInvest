package com.agriinvest.livestock.web;

import java.util.List;

import com.agriinvest.livestock.AnimalCatalogService;
import com.agriinvest.livestock.SpeciesSummary;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Espèces et races, lisibles par tout compte connecté. */
@RestController
class AnimalSpeciesController {

	private final AnimalCatalogService catalog;

	AnimalSpeciesController(AnimalCatalogService catalog) {
		this.catalog = catalog;
	}

	@GetMapping("/api/v1/animal-species")
	List<SpeciesSummary> list() {
		return catalog.listSpecies();
	}
}
