package com.agriinvest.livestock.persistence;

import com.agriinvest.livestock.domain.AnimalBreed;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnimalBreedRepository extends JpaRepository<AnimalBreed, String> {
}
