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

## Première version

Un investisseur découvre une entreprise en vidéo, demande à investir, puis suit le résultat. Priorité aux éleveurs, financement par prêt seul, paiements en dehors de la plateforme. Détails : [ADR-0003](../decisions/ADR-0003-first-version-scope.md).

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
│   ├── .env                             jamais dans Git
│   ├── .env.example
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── services/
│   │   ├── stores/
│   │   └── types/
│   ├── .env                             jamais dans Git
│   ├── .env.example
│   └── package.json
├── tests/
│   ├── e2e/
│   └── integration/
├── ai-memory/
├── docker-compose.yml
└── README.md
```

## Variables d'environnement

Le backend et le frontend ont chacun leur fichier `.env`. Aucune valeur sensible n'est écrite dans le code.

| Fichier | Contenu |
|---|---|
| `backend/.env` | Tous les secrets : accès à PostgreSQL, clés de signature, clés du stockage vidéo et des services externes |
| `frontend/.env` | Configuration publique seulement, par exemple l'adresse de l'API |

- **Aucun secret dans `frontend/.env`** : ses valeurs sont intégrées au code envoyé au navigateur, donc lisibles par tous. Si une fonctionnalité a besoin d'un secret, elle passe par le backend.
- Les fichiers `.env` sont ignorés par Git. Un `.env.example` sans valeur sensible, versionné, liste les variables attendues.
- Toute nouvelle variable est ajoutée au `.env.example` correspondant.
- Spring Boot ne charge pas `.env` tout seul : le chargement est à configurer (Docker Compose ou import dans la configuration Spring).
- En préproduction et en production, les secrets sont fournis par l'hébergeur, pas par un fichier `.env`.
- Un secret publié par erreur doit être remplacé immédiatement : le supprimer de Git ne suffit pas.

## Conventions

- Développement en TDD : le test est écrit avant le code. Règles dans [AGENTS.md](../../AGENTS.md).
- Code et base de données en anglais, interface utilisateur en français.

## À décider

- Style d'API entre frontend et backend (proposé : REST + OpenAPI)
- Authentification et droits de chaque type d'utilisateur
- Espace des entreprises : application séparée ou espace dans la même application
- Support de l'application investisseurs : web mobile, PWA ou application native
- Stockage, conversion et diffusion des vidéos
- Pays visés et cadre légal du financement participatif
- Hébergement et déploiement

Raisons du choix : [ADR-0001](../decisions/ADR-0001-project-foundation.md) pour la stack, [ADR-0002](../decisions/ADR-0002-modular-monolith.md) pour le monolithe.
