-- Comme la mortalité, une production ou une vente est annulée, jamais effacée.
create table production_record (
    id                uuid          primary key,
    batch_id          uuid          not null references animal_batch (id),
    type              text          not null check (type in ('EGGS', 'MILK', 'WEIGHING')),
    produced_on       date          not null,
    -- Œufs en pièces, lait en litres.
    quantity          numeric(12, 2) check (quantity > 0),
    lost_quantity     numeric(12, 2) check (lost_quantity >= 0 and lost_quantity <= quantity),
    average_weight_kg numeric(9, 3) check (average_weight_kg > 0),
    ready_count       integer       check (ready_count >= 0),
    quality           text,
    cancelled_at      timestamptz,
    created_at        timestamptz   not null,
    check (case when type = 'WEIGHING'
        then average_weight_kg is not null and quantity is null and lost_quantity is null
        else quantity is not null and average_weight_kg is null and ready_count is null end)
);

create index production_record_batch on production_record (batch_id, produced_on);

create table livestock_sale (
    id           uuid           primary key,
    farm_id      uuid           not null references livestock_farm (id),
    -- Seulement pour une vente d'animaux, qui réduit l'effectif du lot.
    batch_id     uuid           references animal_batch (id),
    product      text           not null check (product in ('ANIMALS', 'EGGS', 'MILK')),
    sold_on      date           not null,
    quantity     numeric(12, 2) not null check (quantity > 0),
    unit_price   numeric(15, 0) not null check (unit_price > 0),
    currency     text           not null check (currency ~ '^[A-Z]{3}$'),
    customer     text,
    cancelled_at timestamptz,
    created_at   timestamptz    not null,
    check ((product = 'ANIMALS') = (batch_id is not null))
);

create index livestock_sale_farm on livestock_sale (farm_id, sold_on);
create index livestock_sale_batch on livestock_sale (batch_id) where batch_id is not null;
