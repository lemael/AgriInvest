-- Une demande passe à LENT quand l'entreprise clôture ses versements.
alter table investment_request
    drop constraint investment_request_status_check,
    drop constraint investment_request_decision_is_dated,
    add constraint investment_request_status_check check (
        status in ('PENDING', 'CANCELLED', 'ACCEPTED', 'LENT', 'REJECTED', 'UNPAID')),
    add constraint investment_request_decision_is_dated check (
        (status in ('ACCEPTED', 'LENT', 'REJECTED', 'UNPAID')) = (decided_at is not null));

-- Prêt sur l'argent confirmé, aux conditions du projet.
create table loan (
    id                    uuid           primary key,
    request_id            uuid           not null constraint loan_request_unique unique references investment_request (id),
    principal             numeric(15, 0) not null check (principal > 0),
    -- Un chiffre de plus que le montant prêté, car les intérêts peuvent atteindre 100 %.
    total_to_repay        numeric(16, 0) not null check (total_to_repay >= principal),
    currency              text           not null check (currency ~ '^[A-Z]{3}$'),
    -- Intérêt total sur la durée du prêt, pas un taux annuel.
    interest_rate_percent numeric(5, 2)  not null check (interest_rate_percent between 0 and 100),
    duration_months       integer        not null check (duration_months between 1 and 120),
    repayment_mode        text           not null check (repayment_mode in ('AT_END', 'MONTHLY')),
    started_on            date           not null
);

-- Argent rendu hors de la plateforme, déclaré par l'entreprise et confirmé par l'investisseur.
create table repayment (
    id             uuid           primary key,
    request_id     uuid           not null references loan (request_id),
    amount         numeric(15, 0) not null check (amount > 0),
    currency       text           not null check (currency ~ '^[A-Z]{3}$'),
    repaid_on      date           not null,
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

create index repayment_request on repayment (request_id, declared_at);
