alter table investment_request
    add column decided_at       timestamptz,
    add column rejection_reason text,
    drop constraint investment_request_status_check,
    add constraint investment_request_status_check check (status in ('PENDING', 'CANCELLED', 'ACCEPTED', 'REJECTED')),
    add constraint investment_request_decision_is_dated check (
        (status in ('ACCEPTED', 'REJECTED')) = (decided_at is not null)),
    add constraint investment_request_rejection_has_a_reason check (
        (status = 'REJECTED') = (rejection_reason is not null));

create index investment_request_project on investment_request (project_id, created_at);
