-- Les profils déjà créés attendent une vérification.
alter table company
    add column verification_status text   not null default 'PENDING'
        check (verification_status in ('PENDING', 'VERIFIED', 'REJECTED')),
    add column rejection_reason    text,
    -- Dernière décision d'un administrateur, conservée même si le profil repasse en attente.
    add column decided_by          uuid   references account (id),
    add column decided_at          timestamptz,
    -- Détecte une modification faite entre la lecture et la décision.
    add column version             bigint not null default 0,
    add constraint company_rejection_has_reason
        check ((verification_status = 'REJECTED') = (rejection_reason is not null)),
    add constraint company_decision_is_signed
        check (verification_status = 'PENDING' or (decided_by is not null and decided_at is not null));

alter table company
    alter column verification_status drop default,
    alter column version drop default;
