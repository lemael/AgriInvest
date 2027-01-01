-- Demande acceptée dont l'argent n'a jamais été versé : son montant revient au projet.
alter table investment_request
    add column unpaid_at timestamptz,
    drop constraint investment_request_status_check,
    drop constraint investment_request_decision_is_dated,
    add constraint investment_request_status_check check (
        status in ('PENDING', 'CANCELLED', 'ACCEPTED', 'REJECTED', 'UNPAID')),
    add constraint investment_request_decision_is_dated check (
        (status in ('ACCEPTED', 'REJECTED', 'UNPAID')) = (decided_at is not null)),
    add constraint investment_request_unpaid_is_dated check ((status = 'UNPAID') = (unpaid_at is not null));

-- Argent versé hors de la plateforme, déclaré par l'entreprise et confirmé par l'investisseur.
create table disbursement (
    id             uuid           primary key,
    request_id     uuid           not null references investment_request (id),
    amount         numeric(15, 0) not null check (amount > 0),
    currency       text           not null check (currency ~ '^[A-Z]{3}$'),
    received_on    date           not null,
    status         text           not null check (status in ('DECLARED', 'CONFIRMED', 'DISPUTED', 'CANCELLED')),
    declared_at    timestamptz    not null,
    answered_at    timestamptz,
    dispute_reason text,
    cancelled_at   timestamptz,
    version        bigint         not null,
    check (status <> 'DECLARED' or answered_at is null),
    check (status not in ('CONFIRMED', 'DISPUTED') or answered_at is not null),
    check (status <> 'DISPUTED' or dispute_reason is not null),
    check (status <> 'CONFIRMED' or dispute_reason is null),
    check ((status = 'CANCELLED') = (cancelled_at is not null))
);

create index disbursement_request on disbursement (request_id, declared_at);
