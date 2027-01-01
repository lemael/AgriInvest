package com.agriinvest.livestock.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import com.agriinvest.livestock.FarmingMode;
import com.agriinvest.livestock.LivestockFarmDetails;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Version;

@Entity
public class LivestockFarm {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID companyId;

	private String name;

	@ElementCollection
	@CollectionTable(name = "livestock_farm_species", joinColumns = @JoinColumn(name = "farm_id"))
	@Column(name = "species_code")
	private Set<String> speciesCodes = new HashSet<>();

	@ElementCollection
	@CollectionTable(name = "livestock_farm_breed", joinColumns = @JoinColumn(name = "farm_id"))
	@Column(name = "breed_code")
	private Set<String> breedCodes = new HashSet<>();

	@Enumerated(EnumType.STRING)
	private FarmingMode farmingMode;

	private Integer buildingCount;

	private BigDecimal areaHa;

	private Integer animalCapacity;

	private String managerName;

	private LocalDate startedOn;

	@Version
	private long version;

	private Instant createdAt;

	private Instant updatedAt;

	protected LivestockFarm() {
	}

	public LivestockFarm(UUID companyId, LivestockFarmDetails details) {
		this.companyId = companyId;
		apply(details);
		this.createdAt = updatedAt;
	}

	public void update(LivestockFarmDetails details) {
		apply(details);
	}

	private void apply(LivestockFarmDetails details) {
		name = details.name();
		replace(speciesCodes, details.speciesCodes());
		replace(breedCodes, details.breedCodes());
		farmingMode = details.farmingMode();
		buildingCount = details.buildingCount();
		areaHa = details.areaHa();
		animalCapacity = details.animalCapacity();
		managerName = details.managerName();
		startedOn = details.startedOn();
		updatedAt = Instant.now();
	}

	private static void replace(Set<String> current, Set<String> wanted) {
		current.retainAll(wanted);
		current.addAll(wanted);
	}

	public UUID getId() {
		return id;
	}

	/** Les codes sont triés, pour que les réponses soient toujours dans le même ordre. */
	public LivestockFarmDetails getDetails() {
		return new LivestockFarmDetails(name, new TreeSet<>(speciesCodes), new TreeSet<>(breedCodes), farmingMode,
				buildingCount, areaHa, animalCapacity, managerName, startedOn);
	}
}
