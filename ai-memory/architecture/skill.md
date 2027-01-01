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

Un investisseur découvre une entreprise en vidéo, demande à investir, puis suit le résultat. Priorité aux éleveurs, financement par prêt seul, paiements en dehors de la plateforme. Lancement au Cameroun, en XAF. Détails : [ADR-0003](../decisions/ADR-0003-first-version-scope.md).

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
│   │   ├── investor/
│   │   ├── feed/
│   │   ├── shared/
│   │   │   ├── exception/               gestion des erreurs
│   │   │   ├── number/                  nombres décimaux
│   │   │   ├── pagination/              format commun des listes
│   │   │   ├── text/                    nettoyage des textes saisis
│   │   │   ├── time/                    date du jour au Cameroun
│   │   │   └── validation/              contraintes communes (pays)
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

## Gestion des erreurs

Le backend centralise la gestion des erreurs dans `com.agriinvest.shared.exception`.

| Élément | Emplacement |
|---|---|
| Exceptions communes : ressource introuvable, conflit, accès refusé, règle métier non respectée | `shared/exception/` |
| Gestionnaire global, qui transforme les exceptions en réponses HTTP | `shared/exception/` |
| Exceptions propres à un métier, par exemple un projet déjà financé | Module concerné, en étendant une exception commune |

- Toutes les erreurs de l'API ont le même format : Problem Details (RFC 9457).
- Chaque erreur a un `code` stable en anglais (`company-not-found`), que le frontend utilise pour réagir. `detail` est en français pour les erreurs de l'application, mais en anglais pour celles détectées par Spring (URL inconnue, JSON invalide) : le frontend affiche alors son propre message, selon `code`.

| Exception commune | Code HTTP | Usage |
|---|---|---|
| `ResourceNotFoundException` | 404 | La ressource n'existe pas |
| `ForbiddenException` | 403 | L'utilisateur n'a pas le droit |
| `OptimisticLockingFailureException` (Spring) | 409 | Deux modifications simultanées, code `concurrent-modification` |
| `ConflictException` | 409 | Incompatible avec l'état actuel |
| `BusinessRuleException` | 422 | Règle métier non respectée |

- Des champs invalides renvoient une erreur 400 avec le code `validation-failed` et la liste `errors` (`field`, `message` en français), sans répéter les valeurs reçues.
- Sécurité : `not-authenticated` et `invalid-credentials` (401), `access-denied` et `invalid-csrf-token` (403).
- Les contrôleurs ne traitent pas les erreurs eux-mêmes : ils laissent le gestionnaire global répondre.
- Une réponse ne contient jamais de trace technique, de requête SQL ni de donnée sensible. Le détail va dans les journaux du serveur.
- Une erreur inattendue renvoie un code 500 avec un message générique.
- Chaque type d'erreur a son test, écrit en premier (TDD).

## Variables d'environnement

Le backend et le frontend ont chacun leur fichier `.env`. Aucune valeur sensible n'est écrite dans le code.

| Fichier | Contenu |
|---|---|
| `backend/.env` | Tous les secrets : accès à PostgreSQL, premier administrateur, clés de signature, clés du stockage vidéo et des services externes |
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

- Stockage, conversion et diffusion des vidéos
- Agrément et obligations légales au Cameroun (JU-01, JU-02)
- Hébergement et déploiement

Raisons du choix : [ADR-0001](../decisions/ADR-0001-project-foundation.md) pour la stack, [ADR-0002](../decisions/ADR-0002-modular-monolith.md) pour le monolithe, [ADR-0004](../decisions/ADR-0004-technical-choices.md) pour les outils, [ADR-0005](../decisions/ADR-0005-launch-country-cameroon.md) pour le pays de lancement.
