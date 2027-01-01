create table investment_request (
    id           uuid           primary key,
    investor_id  uuid           not null references investor (id),
    project_id   uuid           not null references project (id),
    amount       numeric(15, 0) not null check (amount > 0),
    currency     text           not null check (currency ~ '^[A-Z]{3}$'),
    status       text           not null check (status in ('PENDING', 'CANCELLED')),
    cancelled_at timestamptz,
    version      bigint         not null,
    created_at   timestamptz    not null,
    check ((status = 'CANCELLED') = (cancelled_at is not null))
);

-- Une seule demande en attente par investisseur et par projet.
create unique index investment_request_one_pending on investment_request (investor_id, project_id)
    where status = 'PENDING';

create index investment_request_investor on investment_request (investor_id, created_at);
