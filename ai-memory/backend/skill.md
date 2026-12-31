# Backend

Monolithe modulaire : une seule application Spring Boot, un seul déploiement et une seule base PostgreSQL, avec un code découpé en modules métier. Raisons : [ADR-0002](../decisions/ADR-0002-modular-monolith.md).

Code : `backend/` (vide pour l'instant).

## Stack

| Besoin | Choix | Statut |
|---|---|---|
| Langage | Java 21 | Validé |
| Framework | Spring Boot, dernière version stable compatible avec Java 21 | Validé, version à fixer |
| Base de données | PostgreSQL | Validé |
| Build | Maven (`pom.xml`) | Validé |
| API | REST + JSON, documentée avec OpenAPI | Proposé |
| Accès aux données | Spring Data JPA | Proposé |
| Migrations | Flyway | Proposé |
| Sécurité | Spring Security | Proposé |
| Validation | Jakarta Validation | Proposé |
| Limites entre modules | Spring Modulith | Proposé |
| Tests | JUnit, Testcontainers avec PostgreSQL | Proposé |

## Modules

Package racine : `com.agriinvest`. Un package par module. Les modules sont validés ; les dépendances sont proposées.

| Module | Responsabilité | Dépend de |
|---|---|---|
| `auth` | Comptes, connexion, rôles | — |
| `company` | Profil d'entreprise | `auth` |
| `livestock` | Élevages, lots, mortalité, production, ventes, espèces et races | `company` |
| `agriculture` (après la première version) | Terrains, cultures, production et ventes agricoles | `company` |
| `project` | Projets et besoins de financement (catalogue) | `company` |
| `investment` | Demandes, investissements, suivi et portefeuille | `auth`, `project` |

Responsabilités à placer dans un de ces modules ou dans un nouveau :

- Annonces vidéo et fil de découverte
- Profil d'investisseur et abonnements aux entreprises
- Résultats financiers des entreprises
- Code commun : erreurs, pagination, montants

## Structure d'un module

```text
com.agriinvest.project
├── ProjectService.java      API publique du module
├── ProjectSummary.java      données échangées avec les autres modules
├── web/                     contrôleurs REST, requêtes et réponses
├── domain/                  entités et règles métier
└── persistence/             repositories
```

Seules les classes à la racine du package sont utilisables par les autres modules.

## Règles entre modules

- Appeler un autre module uniquement par son API publique, jamais par ses repositories ou ses entités.
- Aucune dépendance circulaire. Pour prévenir un module dont on ne dépend pas, publier un événement Spring.
- Chaque table appartient à un seul module, qui est le seul à la lire et à l'écrire.
- Référencer une entité d'un autre module par son identifiant (`companyId`), sans relation JPA.
- Les clés étrangères entre tables de modules différents restent autorisées dans PostgreSQL.
- Un test automatique vérifie ces limites à chaque build.

## Règles de code

- Le contrôleur traite le HTTP, le service porte les transactions, le domaine porte les règles métier.
- Ne jamais renvoyer une entité JPA dans l'API : utiliser des `record`.
- Toutes les routes commencent par `/api/v1`. Les listes sont paginées, par curseur pour le fil vidéo.
- Erreurs au format Problem Details (RFC 9457).
- Montants en `BigDecimal` avec leur devise, jamais en `double`.
- Dates et heures enregistrées en UTC.
- Schéma modifié uniquement par des migrations ; Hibernate le valide sans le modifier.

## Sécurité

- Rôles : `COMPANY`, `INVESTOR`, `ADMIN`.
- Chaque accès vérifie le rôle et la propriété : une entreprise ne modifie que ses propres données.
- Les investisseurs reçoivent des indicateurs, pas les données opérationnelles détaillées.
- Secrets fournis par variables d'environnement, jamais dans le code.

## Vidéos

- Fichiers dans un stockage objet ; PostgreSQL ne contient que leurs métadonnées.
- Conversion en tâche de fond, hors de la requête HTTP.

## Tests

Développement en TDD : test qui échoue, code minimal, refactorisation. Règles complètes dans [AGENTS.md](../../AGENTS.md).

- Emplacement : `backend/src/test/java/com/agriinvest/`, avec un package par module comme dans `main`.
- Règles métier : tests unitaires, écrits en premier.
- Modules et repositories : tests d'intégration sur un vrai PostgreSQL.
- API : cas nominal, erreurs de validation et accès refusés.
- Tests couvrant plusieurs applications : `tests/integration/` et `tests/e2e/` à la racine du projet.

## Exploitation

- Profils `dev`, `test` et `prod`.
- Contrôle de santé avec Spring Boot Actuator.
- Application sans état local, pour pouvoir lancer plusieurs instances.

## À décider

- Mode d'authentification : session ou jeton
- Fournisseur de stockage et outil de conversion des vidéos
