create table account (
    id            uuid        primary key,
    -- Toujours en minuscules, pour qu'une adresse ne serve qu'à un seul compte.
    email         text        not null constraint account_email_unique unique check (email = lower(email)),
    password_hash text        not null,
    role          text        not null check (role in ('COMPANY', 'INVESTOR', 'ADMIN')),
    created_at    timestamptz not null
);
