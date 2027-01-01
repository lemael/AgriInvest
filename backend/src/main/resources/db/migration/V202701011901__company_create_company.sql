create table company (
    id                  uuid          primary key,
    -- Un compte ne gère qu'une seule entreprise.
    account_id          uuid          not null constraint company_account_unique unique references account (id),
    name                text          not null,
    legal_form          text          not null check (legal_form in
                            ('SOLE_PROPRIETORSHIP', 'SARL', 'SA', 'SAS', 'COOPERATIVE', 'GIC', 'OTHER')),
    sector              text          not null check (sector in ('AGRICULTURE', 'LIVESTOCK')),
    sub_sector          text,
    founded_on          date,
    registration_number text,
    tax_number          text,
    city                text          not null,
    region              text          not null,
    country             text          not null check (country ~ '^[A-Z]{2}$'),
    phone               text,
    email               text,
    website             text,
    manager_name        text,
    employee_count      integer       check (employee_count >= 0),
    total_area_ha       numeric(12, 2) check (total_area_ha > 0),
    created_at          timestamptz   not null,
    updated_at          timestamptz   not null
);
