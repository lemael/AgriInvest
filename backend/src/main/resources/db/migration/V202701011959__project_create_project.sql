create table project (
    id           uuid        primary key,
    company_id   uuid        not null references company (id),
    title        text        not null,
    description  text        not null,
    status       text        not null check (status in ('DRAFT', 'PUBLISHED', 'WITHDRAWN')),
    published_at timestamptz,
    withdrawn_at timestamptz,
    version      bigint      not null,
    created_at   timestamptz not null,
    updated_at   timestamptz not null,
    check ((status = 'DRAFT') = (published_at is null)),
    check ((status = 'WITHDRAWN') = (withdrawn_at is not null))
);

create index project_company on project (company_id, created_at);
