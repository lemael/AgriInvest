-- Besoin de financement, absent tant que l'entreprise ne l'a pas saisi.
alter table project
    add column amount                numeric(15, 0) check (amount > 0),
    add column minimum_investment    numeric(15, 0) check (minimum_investment > 0 and minimum_investment <= amount),
    -- Intérêt total sur la durée du prêt, pas un taux annuel.
    add column interest_rate_percent numeric(5, 2)  check (interest_rate_percent between 0 and 100),
    add column duration_months       integer        check (duration_months between 1 and 120),
    add column repayment_mode        text           check (repayment_mode in ('AT_END', 'MONTHLY')),
    add column currency              text           check (currency ~ '^[A-Z]{3}$'),
    add constraint project_funding_need_is_complete check (
        num_nulls(amount, minimum_investment, interest_rate_percent, duration_months, repayment_mode, currency) in (0, 6)),
    add constraint project_published_with_funding_need check (status = 'DRAFT' or amount is not null);

-- Utilisation des fonds. Le total est égal au montant recherché (vérifié par l'application).
create table project_expense (
    project_id uuid           not null references project (id) on delete cascade,
    position   integer        not null,
    label      text           not null,
    amount     numeric(15, 0) not null check (amount > 0),
    primary key (project_id, position)
);
