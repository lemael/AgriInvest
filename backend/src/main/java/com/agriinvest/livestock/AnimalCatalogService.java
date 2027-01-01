package com.agriinvest.livestock;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.agriinvest.livestock.SpeciesSummary.BreedSummary;
import com.agriinvest.livestock.domain.AnimalBreed;
import com.agriinvest.livestock.domain.AnimalSpecies;
import com.agriinvest.livestock.persistence.AnimalBreedRepository;
import com.agriinvest.livestock.persistence.AnimalSpeciesRepository;
import com.agriinvest.shared.exception.BusinessRuleException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Espèces et races communes à toute la plateforme. */
@Service
public class AnimalCatalogService {

	private static final Sort BY_NAME = Sort.by("name");

	private final AnimalSpeciesRepository species;
	private final AnimalBreedRepository breeds;

	AnimalCatalogService(AnimalSpeciesRepository species, AnimalBreedRepository breeds) {
		this.species = species;
		this.breeds = breeds;
	}

	@Transactional(readOnly = true)
	public List<SpeciesSummary> listSpecies() {
		var breedsBySpecies = breeds.findAll(BY_NAME).stream().collect(Collectors.groupingBy(
				AnimalBreed::getSpeciesCode,
				Collectors.mapping(breed -> new BreedSummary(breed.getCode(), breed.getName()), Collectors.toList())));
		return species.findAll(BY_NAME).stream()
				.map(found -> new SpeciesSummary(found.getCode(), found.getName(), found.getFarmingType(),
						breedsBySpecies.getOrDefault(found.getCode(), List.of())))
				.toList();
	}

	Set<FarmingType> farmingTypes(Set<String> speciesCodes) {
		return species.findAllById(speciesCodes).stream().map(AnimalSpecies::getFarmingType).collect(Collectors.toSet());
	}

	/** Vérifie que les espèces et les races existent, et que chaque race correspond à une des espèces. */
	void verify(Set<String> speciesCodes, Set<String> breedCodes) {
		if (species.findAllById(speciesCodes).size() != speciesCodes.size()) {
			throw new BusinessRuleException("unknown-species", "Une des espèces choisies n'existe pas.");
		}
		var foundBreeds = breeds.findAllById(breedCodes);
		if (foundBreeds.size() != breedCodes.size()) {
			throw new BusinessRuleException("unknown-breed", "Une des races choisies n'existe pas.");
		}
		if (!foundBreeds.stream().allMatch(breed -> speciesCodes.contains(breed.getSpeciesCode()))) {
			throw new BusinessRuleException("breed-species-mismatch",
					"Une des races choisies ne correspond à aucune espèce choisie.");
		}
	}
}
