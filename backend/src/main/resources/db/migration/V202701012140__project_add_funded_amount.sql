-- Total des demandes acceptées. Augmente seulement, dans la même transaction que l'acceptation.
alter table project
    add column funded_amount numeric(15, 0) not null default 0,
    add constraint project_funded_amount_within_need check (funded_amount >= 0 and funded_amount <= coalesce(amount, 0));
