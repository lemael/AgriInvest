create table animal_batch (
    id                  uuid           primary key,
    farm_id             uuid           not null references livestock_farm (id),
    name                text           not null,
    species_code        text           not null,
    breed_code          text           references animal_breed (code),
    category            text,
    sex                 text           check (sex in ('MALE', 'FEMALE', 'MIXED')),
    stage               text           not null check (stage in ('GROWING', 'BREEDING')),
    initial_count       integer        not null check (initial_count > 0),
    arrived_on          date           not null,
    age_at_arrival_days integer        check (age_at_arrival_days >= 0),
    average_weight_kg   numeric(9, 3)  check (average_weight_kg > 0),
    origin              text,
    unit_purchase_price numeric(15, 0) check (unit_purchase_price >= 0),
    currency            text           not null check (currency ~ '^[A-Z]{3}$'),
    created_at          timestamptz    not null,
    updated_at          timestamptz    not null,
    -- Un élevage garde les espèces de ses lots.
    foreign key (farm_id, species_code) references livestock_farm_species (farm_id, species_code)
);

create index animal_batch_farm on animal_batch (farm_id, arrived_on);

-- Une déclaration n'est jamais effacée : une erreur est annulée, et reste visible.
create table mortality_record (
    id              uuid        primary key,
    batch_id        uuid        not null references animal_batch (id),
    occurred_on     date        not null,
    death_count     integer     not null check (death_count > 0),
    presumed_cause  text,
    confirmed_cause text,
    cancelled_at    timestamptz,
    created_at      timestamptz not null
);

create index mortality_record_batch on mortality_record (batch_id, occurred_on);
