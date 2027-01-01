package com.agriinvest.livestock.persistence;

import com.agriinvest.livestock.domain.AnimalSpecies;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnimalSpeciesRepository extends JpaRepository<AnimalSpecies, String> {
}
