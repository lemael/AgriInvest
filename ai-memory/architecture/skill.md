# Architecture

## Produit

Plateforme de découverte et de financement d'entreprises agricoles et d'élevage, avec un fil vidéo vertical inspiré de TikTok et un catalogue des besoins de financement. Description complète : [README du projet](../../README.md).

Deux types d'utilisateurs : entreprises et investisseurs. L'application AgriInvest est destinée aux investisseurs.

## Stack

| Couche | Technologie | Dossier | Fiche |
|---|---|---|---|
| Frontend | Vue 3 + TypeScript | `frontend/` | [frontend](../frontend/skill.md) |
| Backend | Spring Boot + Java 21 | `backend/` | [backend](../backend/skill.md) |
| Base de données | PostgreSQL | — | [database](../database/skill.md) |

`infrastructure/` est réservé au déploiement ; son contenu n'est pas défini.

## Relations

```text
Vue 3 (navigateur) --> Spring Boot --> PostgreSQL
```

Le backend est un monolithe modulaire : une seule application, découpée en modules métier.

Le frontend n'accède jamais directement à la base : tout passe par le backend.

## Structure cible

Les dossiers sont créés au fur et à mesure du développement.

```text
AgriInvest/
├── backend/
│   ├── src/main/java/com/agriinvest/
│   │   ├── auth/
│   │   ├── company/
│   │   ├── livestock/
│   │   ├── agriculture/
│   │   ├── project/
│   │   └── investment/
│   ├── src/main/resources/
│   ├── src/test/java/com/agriinvest/    mêmes modules que main
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── services/
│   │   ├── stores/
│   │   └── types/
│   └── package.json
├── tests/
│   ├── e2e/
│   └── integration/
├── ai-memory/
├── docker-compose.yml
└── README.md
```

## Conventions

- Développement en TDD : le test est écrit avant le code. Règles dans [AGENTS.md](../../AGENTS.md).
- Code et base de données en anglais, interface utilisateur en français.

## À décider

- Style d'API entre frontend et backend (proposé : REST + OpenAPI)
- Authentification et droits de chaque type d'utilisateur
- Espace des entreprises : application séparée ou espace dans la même application
- Support de l'application investisseurs : web mobile, PWA ou application native
- Stockage, conversion et diffusion des vidéos
- Circuit des paiements : dans la plateforme ou en dehors
- Pays visés et cadre légal du financement participatif
- Hébergement et déploiement

Raisons du choix : [ADR-0001](../decisions/ADR-0001-project-foundation.md) pour la stack, [ADR-0002](../decisions/ADR-0002-modular-monolith.md) pour le monolithe.
