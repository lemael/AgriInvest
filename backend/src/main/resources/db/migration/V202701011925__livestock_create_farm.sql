-- Listes communes à toute la plateforme. Le code est stable, le nom est affiché en français.
create table animal_species (
    code         text primary key check (code ~ '^[A-Z][A-Z0-9_]*$'),
    name         text not null unique,
    farming_type text not null check (farming_type in ('POULTRY', 'CATTLE', 'PIG', 'GOAT', 'SHEEP', 'FISH'))
);

create table animal_breed (
    code         text primary key check (code ~ '^[A-Z][A-Z0-9_]*$'),
    species_code text not null references animal_species (code),
    name         text not null,
    unique (species_code, name)
);

insert into animal_species (code, name, farming_type) values
    ('CHICKEN', 'Poulet', 'POULTRY'),
    ('CATTLE', 'Bovin', 'CATTLE'),
    ('PIG', 'Porc', 'PIG'),
    ('GOAT', 'Chèvre', 'GOAT'),
    ('SHEEP', 'Mouton', 'SHEEP'),
    ('FISH', 'Poisson', 'FISH');

insert into animal_breed (code, species_code, name) values
    ('COBB_500', 'CHICKEN', 'Cobb 500'),
    ('ROSS_308', 'CHICKEN', 'Ross 308'),
    ('HOLSTEIN', 'CATTLE', 'Holstein');

create table livestock_farm (
    id              uuid           primary key,
    company_id      uuid           not null references company (id),
    name            text           not null,
    farming_mode    text           check (farming_mode in ('INTENSIVE', 'SEMI_INTENSIVE', 'EXTENSIVE')),
    building_count  integer        check (building_count >= 0),
    area_ha         numeric(12, 2) check (area_ha > 0),
    animal_capacity integer        check (animal_capacity > 0),
    manager_name    text,
    started_on      date,
    version         bigint         not null,
    created_at      timestamptz    not null,
    updated_at      timestamptz    not null
);

create index livestock_farm_company on livestock_farm (company_id, name, id);

create table livestock_farm_species (
    farm_id      uuid not null references livestock_farm (id) on delete cascade,
    species_code text not null references animal_species (code),
    primary key (farm_id, species_code)
);

create table livestock_farm_breed (
    farm_id    uuid not null references livestock_farm (id) on delete cascade,
    breed_code text not null references animal_breed (code),
    primary key (farm_id, breed_code)
);
