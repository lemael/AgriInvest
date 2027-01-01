-- L'adresse e-mail de l'investisseur est celle de son compte.
create table investor (
    id         uuid        primary key,
    account_id uuid        not null constraint investor_account_unique unique references account (id),
    type       text        not null check (type in ('INDIVIDUAL', 'ORGANIZATION')),
    name       text        not null,
    first_name text,
    phone      text        not null,
    city       text        not null,
    country    text        not null check (country ~ '^[A-Z]{2}$'),
    created_at timestamptz not null,
    updated_at timestamptz not null,
    constraint investor_first_name_depends_on_type check ((type = 'INDIVIDUAL') = (first_name is not null))
);
