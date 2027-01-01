-- Liée au compte et non au profil : un investisseur s'abonne sans profil.
create table company_subscription (
    id         uuid        primary key,
    account_id uuid        not null references account (id),
    company_id uuid        not null references company (id),
    created_at timestamptz not null,
    constraint company_subscription_unique unique (account_id, company_id)
);

create index company_subscription_company on company_subscription (company_id);
