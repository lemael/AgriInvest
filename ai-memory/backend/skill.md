# Backend

Monolithe modulaire : une seule application Spring Boot, un seul déploiement et une seule base PostgreSQL, avec un code découpé en modules métier. Raisons : [ADR-0002](../decisions/ADR-0002-modular-monolith.md).

Code : `backend/`.

Choix techniques : [ADR-0004](../decisions/ADR-0004-technical-choices.md).

## Stack

| Besoin | Choix | Statut |
|---|---|---|
| Langage | Java 21 | Validé |
| Framework | Spring Boot 4.2.1 | Validé |
| Base de données | PostgreSQL | Validé |
| Build | Maven (`pom.xml`) | Validé |
| API | REST + JSON, documentée avec OpenAPI | Validé |
| Accès aux données | Spring Data JPA | Validé |
| Migrations | Flyway | Validé |
| Sécurité | Spring Security | Validé |
| Validation | Jakarta Validation | Validé |
| Limites entre modules | Spring Modulith | Validé |
| Tests | JUnit, Testcontainers avec PostgreSQL | Validé |

Chaque dépendance est ajoutée avec la tâche qui l'utilise.

## Commandes

Depuis `backend/`, avec Docker démarré :

| Commande | Effet |
|---|---|
| `./mvnw test` | Tests unitaires (`*Test`), rapides et sans Docker |
| `./mvnw verify` | Tous les tests, y compris l'intégration (`*IT`) sur un PostgreSQL jetable |
| `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev` | Lance l'application sur le port 8081 avec la base locale |
| `./mvnw clean test-compile` | Recompile tout. À faire si les tests échouent avec `NoClassDefFoundError`, surtout après un changement de branche |

- Toujours vérifier le nombre de tests lancés, pas seulement `BUILD SUCCESS`. L'extension Java de VS Code recompile `target/` en même temps que Maven : des tests peuvent être ignorés sans erreur. En cas de doute, lancer les tests sur une copie de `backend/` placée hors du projet.
- Port 8081, car 8080 est souvent déjà occupé sur la machine de développement.
- Le profil `dev` lit `backend/.env`. Sans ce profil, la connexion vient des variables `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` et `SPRING_DATASOURCE_PASSWORD`.
- Un test d'intégration porte l'annotation `@IntegrationTest` : application complète et PostgreSQL jetable, partagés entre les classes de test. Un test ne doit donc pas dépendre des données laissées par un autre.
- `TestBrowser` envoie des requêtes HTTP en gérant les cookies et le jeton CSRF comme un navigateur. `signUpAs("COMPANY")` crée un compte et le connecte. `loginAsAdmin()` connecte l'administrateur des tests.
- Dans `PostgresTestConfiguration`, garder la même version de PostgreSQL que `docker-compose.yml`.

## Intégration continue

`.github/workflows/backend.yml` lance `./mvnw verify` sur chaque pull request et à chaque changement de `main`. Ne pas fusionner si cette vérification échoue. Les rapports de test sont conservés 7 jours en cas d'échec.

## Modules

Package racine : `com.agriinvest`. Un package par module. Les modules sont validés ; les dépendances sont proposées.

| Module | Responsabilité | Dépend de |
|---|---|---|
| `shared` | Erreurs, pagination, montants, configuration commune | — |
| `auth` | Comptes, connexion, rôles | `shared` |
| `company` | Profil, vérification et résultats financiers de l'entreprise | `auth` |
| `investor` | Profil d'investisseur et abonnements aux entreprises | `auth`, `company` |
| `livestock` | Élevages, lots, mortalité, production, ventes, espèces et races | `auth`, `company` |
| `agriculture` (après la première version) | Terrains, cultures, production et ventes agricoles | `company` |
| `project` | Projets et besoins de financement (catalogue) | `auth`, `company` |
| `feed` | Annonces vidéo et fil de découverte | `company`, `project` |
| `investment` | Demandes, investissements, suivi et portefeuille | `auth`, `investor`, `project` |

Tous les modules peuvent utiliser `shared`, y compris ses sous-packages comme `shared.exception` : c'est un module ouvert de Spring Modulith.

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
- Un module qui a des routes dépend aussi de `auth`, pour connaître le compte connecté.
- Les clés étrangères entre tables de modules différents restent autorisées dans PostgreSQL.
- `ModuleBoundariesTest` vérifie à chaque build les cycles, l'accès aux classes internes et les dépendances non autorisées. Il ne vérifie pas la propriété des tables.
- Chaque nouveau module a un `package-info.java` qui déclare ses dépendances autorisées, selon le tableau des modules :

```java
@ApplicationModule(allowedDependencies = {"auth", "company", "shared"})
package com.agriinvest.project;
```

## Règles de code

- Le contrôleur traite le HTTP, le service porte les transactions, le domaine porte les règles métier.
- Ne jamais renvoyer une entité JPA dans l'API : utiliser des `record`.
- Toutes les routes commencent par `/api/v1`. Les listes sont paginées, par curseur pour le fil vidéo. Les autres renvoient `PageResponse` (`items`, `page`, `size`, `totalItems`) de `shared/pagination/`, avec 100 éléments au maximum. Exception : les listes communes courtes, comme les espèces, sont renvoyées entières.
- Erreurs au format Problem Details (RFC 9457), gérées dans `shared/exception/`. Règles dans [architecture](../architecture/skill.md).
- Montants en `BigDecimal` avec leur devise, jamais en `double`. Devise de lancement : XAF, sans décimales.
- Dates et heures enregistrées en UTC. La date du jour est celle du Cameroun : utiliser l'horloge `Clock` de `shared/time/`, que la validation utilise aussi.
- `REPEATABLE_READ` seulement pour les lectures qui combinent plusieurs tables. Avec une écriture, deux requêtes simultanées donneraient une erreur 500 au lieu de 409.
- Schéma modifié uniquement par des migrations ; Hibernate le valide sans le modifier.
- Un champ qui peut être vide, dans un envoi ou une réponse, porte `@Nullable` (`org.jspecify.annotations`). Voir « Documentation de l'API ».

## Documentation de l'API

Raisons : [ADR-0020](../decisions/ADR-0020-api-documentation.md).

- À lire avec le profil `dev` sur http://localhost:8081/swagger-ui.html, sans connexion. Masquée partout ailleurs : ne jamais l'activer dans `application.yml`.
- `backend/openapi.json` en est la copie versionnée. Le frontend en tire ses types (FE-05). Ne pas le modifier à la main.
- Après un changement de l'API, `ApiDocumentationIT` échoue. Lancer `./mvnw verify -Dit.test=ApiDocumentationIT`, puis `cp target/openapi.json openapi.json`, et relire la différence.
- `TestBrowser` compare chaque échange des tests à ce fichier (`ApiContract`) : route ou statut absent, champ de réponse inconnu, champ vide sans `@Nullable`.
- Des paramètres d'URL réunis dans un `record`, comme `CatalogFilter`, portent aussi `@ParameterObject`.
- Deux `record` reçus ou renvoyés par l'API ne portent jamais le même nom, même dans deux modules : springdoc les confondrait.
- Chaque opération porte le nom du contrôleur et de la méthode, par exemple `projectCatalogRead`. Renommer l'un ou l'autre change ce nom dans le frontend.
- Le rôle est lu dans `@PreAuthorize`. Les erreurs communes et les réglages sont dans `shared/documentation/`.

## Sécurité

- Inscription : `POST /api/v1/auth/register`, avec e-mail, mot de passe et rôle `COMPANY` ou `INVESTOR`. Un compte `ADMIN` ne peut pas être créé ainsi.
- Premier administrateur : créé au démarrage à partir de `ADMIN_EMAIL` et `ADMIN_PASSWORD` (`backend/.env` en local). Vides, aucun compte n'est créé. Un compte existant n'est jamais modifié.
- Mot de passe : 12 caractères au minimum, 72 octets au maximum (limite de bcrypt). Seul le hash est enregistré.
- E-mail enregistré en minuscules, unique dans la base.
- Aucun mot de passe ni e-mail dans les journaux. Une requête contenant un secret redéfinit `toString()`.
- Connexion : `POST /api/v1/auth/login`. Compte connecté : `GET /api/v1/auth/me`. Déconnexion : `POST /api/v1/auth/logout`.
- Session : cookie `HttpOnly`, `Secure` et `SameSite=Lax`, qui expire après 12 heures sans activité. En profil `dev`, `Secure` est désactivé car l'application est servie en HTTP.
- Sessions gardées en mémoire : un redémarrage déconnecte tout le monde. Les enregistrer dans PostgreSQL avant de lancer plusieurs instances (DO-12).
- CSRF : le serveur envoie le cookie `XSRF-TOKEN`. Le client renvoie sa valeur dans l'en-tête `X-XSRF-TOKEN` pour toute requête autre que GET. Le jeton change à chaque connexion : toujours relire le cookie.
- Toute nouvelle route exige d'être connecté, sauf si `SecurityConfiguration` l'autorise explicitement.
- Dans un contrôleur, le compte connecté s'obtient avec `@AuthenticationPrincipal AccountSummary`.
- Rôles : `COMPANY`, `INVESTOR`, `ADMIN`.
- Chaque contrôleur réservé à un rôle porte `@PreAuthorize("hasRole('COMPANY')")`, avec un test qui vérifie le refus des autres rôles (403 `access-denied`). Sans cette annotation, tout compte connecté a accès.
- Retrouver les données par le compte connecté, jamais par un identifiant de compte ou d'entreprise envoyé par le client.
- Chaque accès vérifie le rôle et la propriété : une entreprise ne modifie que ses propres données.
- Les investisseurs reçoivent des indicateurs, pas les données opérationnelles détaillées.
- Secrets fournis par variables d'environnement, jamais dans le code.

## API `company`

| Route | Rôle | Effet |
|---|---|---|
| `POST /api/v1/companies` | `COMPANY` | Crée le profil. 409 `company-already-exists` si le compte en a déjà un |
| `GET /api/v1/companies/me` | `COMPANY` | Lit son profil. 404 `company-not-found` s'il n'existe pas |
| `PUT /api/v1/companies/me` | `COMPANY` | Remplace tout le profil : un champ absent est effacé |
| `GET /api/v1/companies/{id}` | `INVESTOR` | Informations publiques d'une entreprise vérifiée. 404 `company-not-found` sinon |
| `GET /api/v1/admin/companies?status=PENDING&page=0&size=20` | `ADMIN` | Dossiers par statut, les plus anciens d'abord |
| `GET /api/v1/admin/companies/{id}` | `ADMIN` | Dossier complet, avec sa `version` |
| `POST /api/v1/admin/companies/{id}/approve` | `ADMIN` | Accepte. Corps : `version` |
| `POST /api/v1/admin/companies/{id}/reject` | `ADMIN` | Refuse ou retire. Corps : `version`, `reason` |

Une décision est refusée (409) si le dossier a changé (`company-changed`) ou si elle est déjà prise (`decision-already-taken`). Règles : [ADR-0007](../decisions/ADR-0007-company-verification.md).

`CompanyProfile`, `CompanyReview` et `CompanyDetails` contiennent des données privées : ne jamais les renvoyer à un investisseur. Utiliser `VerifiedCompany`.

## API `livestock`

| Route | Rôle | Effet |
|---|---|---|
| `GET /api/v1/animal-species` | Tout compte connecté | Espèces avec leurs races |
| `POST /api/v1/livestock-farms` | `COMPANY` | Crée un élevage |
| `GET /api/v1/livestock-farms?page=0&size=20` | `COMPANY` | Ses élevages, par nom |
| `GET /api/v1/livestock-farms/{id}` | `COMPANY` | Lit un élevage |
| `PUT /api/v1/livestock-farms/{id}` | `COMPANY` | Remplace tout l'élevage : un champ absent est effacé |
| `POST /api/v1/livestock-farms/{farmId}/animal-batches` | `COMPANY` | Crée un lot |
| `GET /api/v1/livestock-farms/{farmId}/animal-batches?page=0&size=20` | `COMPANY` | Lots de l'élevage, du plus récent au plus ancien |
| `GET /api/v1/animal-batches/{id}` | `COMPANY` | Lit un lot, avec son effectif actuel |
| `PUT /api/v1/animal-batches/{id}` | `COMPANY` | Remplace les informations du lot |
| `POST /api/v1/animal-batches/{batchId}/mortality-records` | `COMPANY` | Déclare des morts |
| `GET /api/v1/animal-batches/{batchId}/mortality-records?page=0&size=20` | `COMPANY` | Déclarations du lot, y compris annulées |
| `PUT /api/v1/mortality-records/{id}/confirmed-cause` | `COMPANY` | Enregistre la cause confirmée. Corps : `confirmedCause` |
| `POST /api/v1/mortality-records/{id}/cancel` | `COMPANY` | Annule une déclaration |
| `POST /api/v1/animal-batches/{batchId}/production-records` | `COMPANY` | Enregistre des œufs, du lait ou une pesée |
| `GET /api/v1/animal-batches/{batchId}/production-records?page=0&size=20` | `COMPANY` | Production du lot, y compris annulée |
| `POST /api/v1/production-records/{id}/cancel` | `COMPANY` | Annule une production |
| `POST /api/v1/livestock-farms/{farmId}/livestock-sales` | `COMPANY` | Enregistre une vente |
| `GET /api/v1/livestock-farms/{farmId}/livestock-sales?page=0&size=20` | `COMPANY` | Ventes de l'élevage, y compris annulées |
| `POST /api/v1/livestock-sales/{id}/cancel` | `COMPANY` | Annule une vente |

- Il faut d'abord un profil d'entreprise, sinon 404 `company-not-found`.
- Les données d'une autre entreprise donnent la même erreur 404 que des données inexistantes : `livestock-farm-not-found`, `animal-batch-not-found`, `mortality-record-not-found`, `production-record-not-found` ou `livestock-sale-not-found`.
- Espèces ou races incohérentes : 422 `unknown-species`, `unknown-breed`, `breed-species-mismatch` ou `species-not-in-farm`. Retirer une espèce utilisée par un lot : 409 `species-in-use`.
- Effectif ou dates incohérents : 422 `not-enough-animals`, `initial-count-too-low` ou `date-before-arrival`. Déjà annulé : 409 `mortality-record-cancelled`, `production-record-cancelled` ou `livestock-sale-cancelled`.
- Production ou vente incohérente : 422 `production-fields-mismatch`, `sale-fields-mismatch`, `lost-quantity-too-high` ou `product-species-mismatch`. Changer l'espèce d'un lot utilisé : 409 `batch-in-use`. Règles : [ADR-0009](../decisions/ADR-0009-production-and-sales.md).
- Avant de changer l'effectif d'un lot, le bloquer avec `AnimalBatchService.lock` ([ADR-0008](../decisions/ADR-0008-animal-count.md)).

## API `investor`

### Profil, rôle `INVESTOR`

Un investisseur n'accède qu'à son propre profil.

| Route | Effet |
|---|---|
| `POST /api/v1/investors` | Crée le profil. 409 `investor-already-exists` si le compte en a déjà un |
| `GET /api/v1/investors/me` | Lit son profil. 404 `investor-not-found` s'il n'existe pas |
| `PUT /api/v1/investors/me` | Remplace tout le profil |

Prénom incohérent avec le type : 422 `first-name-required` ou `first-name-not-allowed`. Règles : [ADR-0013](../decisions/ADR-0013-investor-privacy.md).

### Abonnements

| Route | Rôle | Effet |
|---|---|---|
| `PUT /api/v1/companies/{id}/subscription` | `INVESTOR` | S'abonne, sans corps. 404 `company-not-found` si l'entreprise n'est pas vérifiée |
| `DELETE /api/v1/companies/{id}/subscription` | `INVESTOR` | Se désabonne |
| `GET /api/v1/companies/{id}/subscription` | `INVESTOR` | Indique s'il est abonné : `subscribed` |
| `GET /api/v1/investors/me/subscriptions?page=0&size=20` | `INVESTOR` | Entreprises suivies et vérifiées, les dernières suivies d'abord |
| `GET /api/v1/companies/me/subscribers` | `COMPANY` | Nombre d'abonnés seulement : `count` |

- Aucun profil d'investisseur n'est demandé.
- S'abonner ou se désabonner deux fois donne la même réponse 204.

## API `project`

### Ses propres projets, rôle `COMPANY`

| Route | Effet |
|---|---|
| `POST /api/v1/companies/me/projects` | Crée un brouillon |
| `GET /api/v1/companies/me/projects?page=0&size=20` | Ses projets, du plus récent au plus ancien |
| `GET /api/v1/companies/me/projects/{id}` | Lit un projet. 404 `project-not-found` s'il n'existe pas ou appartient à une autre entreprise |
| `PUT /api/v1/companies/me/projects/{id}` | Modifie le titre et la description d'un brouillon |
| `PUT /api/v1/companies/me/projects/{id}/funding-need` | Enregistre le besoin de financement d'un brouillon |
| `POST /api/v1/companies/me/projects/{id}/publish` | Publie. 422 `company-not-verified` ou `funding-need-missing` |
| `POST /api/v1/companies/me/projects/{id}/withdraw` | Retire définitivement un projet publié |

Action interdite par le statut : 409 `project-not-draft` ou `project-not-published`. Besoin incohérent : 422 `expenses-total-mismatch` ou `minimum-above-amount`. Règles : [ADR-0010](../decisions/ADR-0010-project-publication.md) et [ADR-0011](../decisions/ADR-0011-funding-need.md).

### Catalogue, rôle `INVESTOR`

| Route | Effet |
|---|---|
| `GET /api/v1/projects?page=0&size=20` | Projets publiés d'entreprises vérifiées, pas encore entièrement financés, les plus récents d'abord |
| `GET /api/v1/projects/{id}` | Lit un projet publié d'une entreprise vérifiée, même entièrement financé. 404 `project-not-found` sinon |

Filtres facultatifs de la liste : `sector`, `region`, `companyId`, `minAmount`, `maxAmount`, `maxDurationMonths`, `repaymentMode`. Règles : [ADR-0012](../decisions/ADR-0012-project-catalog.md).

## API `investment`

### Ses demandes, rôle `INVESTOR`

Il faut un profil d'investisseur, sinon 404 `investor-not-found`.

| Route | Effet |
|---|---|
| `POST /api/v1/projects/{projectId}/investment-requests` | Demande à investir. Corps : `amount` |
| `GET /api/v1/investors/me/investment-requests?page=0&size=20` | Ses demandes, même annulées, les plus récentes d'abord |
| `POST /api/v1/investment-requests/{id}/cancel` | Annule une demande en attente |

- Montant hors limites : 422 `amount-below-minimum` ou `amount-above-need`. Plus rien à financer : 409 `project-fully-funded`.
- Demande impossible : 409 `investment-request-already-pending` ou `investment-request-not-pending`.
- Demande d'un autre investisseur : 404 `investment-request-not-found`.

Règles : [ADR-0014](../decisions/ADR-0014-investment-requests.md).

### Demandes reçues, rôle `COMPANY`

Routes sous `/api/v1/companies/me/projects/{projectId}/investment-requests` :

| Route | Effet |
|---|---|
| `GET ?status=PENDING&page=0&size=20` | Demandes reçues, sauf celles annulées, les plus récentes d'abord. `status` est facultatif |
| `POST /{id}/accept` | Accepte le montant entier. La réponse contient le téléphone et l'e-mail |
| `POST /{id}/reject` | Refuse. Corps : `reason` |

- Acceptation impossible : 409 `investment-request-not-pending` ou `project-not-published`, 422 `amount-above-need` ou `company-not-verified`.
- Avant d'accepter un montant, bloquer le projet avec `ProjectService.lock`.
- `InvestorIdentity` contient des données privées : ne jamais le renvoyer à une entreprise. Utiliser `RequestingInvestor`.

Règles : [ADR-0015](../decisions/ADR-0015-request-decision.md).

### Versements

Pour l'entreprise, le début des routes est `/api/v1/companies/me/projects/{projectId}/investment-requests/{requestId}`. Pour l'investisseur, c'est `/api/v1/investment-requests/{requestId}`.

| Route | Rôle | Effet |
|---|---|---|
| `POST …/disbursements` | `COMPANY` | Déclare une somme reçue. Corps : `amount`, `receivedOn` |
| `POST …/disbursements/{id}/cancel` | `COMPANY` | Annule un versement pas encore confirmé |
| `POST …/mark-unpaid` | `COMPANY` | Abandonne une demande jamais versée et rend son montant au projet |
| `POST …/disbursements/{id}/confirm` | `INVESTOR` | Confirme |
| `POST …/disbursements/{id}/dispute` | `INVESTOR` | Conteste. Corps : `reason` |
| `GET …/disbursements?page=0&size=20` | Les deux | Historique, même annulé, le plus récent d'abord |

- Versement refusé : 422 `amount-above-accepted` ou `date-before-acceptance`, 409 `investment-request-not-accepted`.
- Versement déjà confirmé ou annulé : 409 `disbursement-closed`. Abandon impossible : 409 `disbursement-exists`.
- Les listes de demandes donnent les totaux dans `disbursements` : `confirmed` et `unconfirmed`.

Règles : [ADR-0016](../decisions/ADR-0016-disbursements.md).

### Prêts et remboursements

Mêmes débuts de routes que pour les versements.

| Route | Rôle | Effet |
|---|---|---|
| `POST …/close-disbursements` | `COMPANY` | Clôture les versements et commence le prêt |
| `GET …/loan` | Les deux | Prêt, statut, reste à rembourser et échéances. 404 `loan-not-found` avant la clôture |
| `POST …/repayments` | `COMPANY` | Déclare un remboursement. Corps : `amount`, `repaidOn` |
| `POST …/repayments/{id}/cancel` | `COMPANY` | Annule un remboursement pas encore confirmé |
| `POST …/repayments/{id}/confirm` | `INVESTOR` | Confirme |
| `POST …/repayments/{id}/dispute` | `INVESTOR` | Conteste. Corps : `reason` |
| `GET …/repayments?page=0&size=20` | Les deux | Historique, même annulé, le plus récent d'abord |

- Clôture refusée : 409 `disbursement-unanswered`, `no-confirmed-disbursement` ou `investment-request-not-accepted`.
- Remboursement refusé : 422 `amount-above-remaining` ou `date-before-loan`. Déjà confirmé ou annulé : 409 `repayment-closed`.
- `DeclaredPayment` porte les règles communes aux versements et aux remboursements.
- `RequestAccess` retrouve une demande en vérifiant son propriétaire : l'utiliser pour toute nouvelle action sur une demande.

Règles : [ADR-0017](../decisions/ADR-0017-loans-and-repayments.md).

### Portefeuille, rôle `INVESTOR`

| Route | Effet |
|---|---|
| `GET /api/v1/investors/me/portfolio` | Totaux : prêté, remboursé, reste, retard, gain |
| `GET /api/v1/investors/me/investments?page=0&size=20` | Ses investissements, avec l'état du prêt, les derniers acceptés d'abord |

- Les entreprises suivies viennent de `GET /api/v1/investors/me/subscriptions`.
- `loan` est absent tant que l'entreprise n'a pas clôturé les versements.
- `CompanyService.findReferences` et `ProjectCatalogService.findFunded` ne contrôlent aucun accès : les réserver aux entreprises et projets déjà financés par l'investisseur.

Règles : [ADR-0018](../decisions/ADR-0018-portfolio.md).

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

- Fournisseur de stockage et outil de conversion des vidéos
