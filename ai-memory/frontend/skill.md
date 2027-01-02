# Frontend

- Framework : Vue 3
- Langage : TypeScript
- Build : Vite, avec npm
- Navigation : Vue Router
- État partagé : Pinia
- Styles : Tailwind CSS
- Tests : Vitest pour les composants, Playwright pour les parcours complets
- Format : PWA, conçue d'abord pour le mobile
- Code : `frontend/`

Playwright et la PWA ne sont pas encore installés : chaque dépendance est ajoutée avec la tâche qui l'utilise.

## Commandes

Depuis `frontend/`, avec Node.js 22.22.2 ou plus récent :

| Commande | Effet |
|---|---|
| `npm ci` | Installe les versions exactes de `package-lock.json` |
| `npm run dev` | Lance l'application sur http://localhost:5173 |
| `npm test` | Lance tous les tests une fois |
| `npm run test:watch` | Relance les tests à chaque changement |
| `npm run generate:api` | Régénère `src/types/api.ts` depuis `backend/openapi.json` |
| `npm run type-check` | Vérifie les types du code et des tests |
| `npm run build` | Vérifie les types, puis construit l'application dans `dist/` |

Vitest ne vérifie pas les types : lancer aussi `npm run build` avant de terminer une tâche.

TypeScript reste en version 6 : c'est celle du modèle officiel de Vue.

## Intégration continue

`.github/workflows/frontend.yml` lance les tests, la vérification des types et le build sur chaque pull request et à chaque changement de `main`. Ne pas fusionner si cette vérification échoue.

## Écrans de l'application investisseurs

### 1. Découverte (Home)

En attendant le stockage des vidéos (D-11), l'application s'ouvre sur le catalogue des projets à financer.

- Vidéos des entreprises (provenant de la rubrique "actualité de l'entreprise" du profil entreprise)
- Défilement vertical des vidéos (inspiré de TikTok)
- Bouton « S'abonner »
- Bouton « Investir »

### 2. Profil entreprise
liste d'onglets avec les informations suivantes :
- Présentation (texte "Description de l'entreprise" et photos (1-3) "des photo du gerant et de l'entreprise")
- Chiffres de vente (Tableaux)
- Historique financier (Tableaux et graphiques)
- Projets disponibles (Photos et vidéos)
- photos et vidéos de l'actualité de l'entreprise

### 3. Profil entreprise - rubrique (Investissements)

- Liste des besoins
- Montant recherché
- Utilisation des fonds
- Conditions de financement

### 4. Profil investisseur - Mon portefeuille

- Entreprises suivies
- Investissements réalisés
- Historique des transactions
- Remboursements et résultats

## Navigation

La barre du bas dépend du rôle : « Projets », « Portefeuille » et « Compte » pour un investisseur, « Entreprise » et « Compte » pour une entreprise, « Vérifications » et « Compte » pour un administrateur. « Découverte » s'ajoutera en premier quand les vidéos seront prêtes (D-11).

| Adresse | Page | Entrée signalée |
|---|---|---|
| `/` | Renvoie vers la première page du rôle (`homes` dans `router/index.ts`) | |
| `/projets` | `ProjectsPage` | Projets |
| `/projets/:id` | `ProjectPage` | Projets |
| `/projets/:id/investir` | `InvestPage` | Projets |
| `/entreprises/:id` | `CompanyPage`, ouverte depuis un projet | Projets |
| `/portefeuille` | `PortfolioPage` | Portefeuille |
| `/portefeuille/:requestId` | `PaymentsPage` | Portefeuille |
| `/entreprise` | `MyCompanyPage` | Entreprise |
| `/entreprise/profil` | `CompanyProfilePage` | Entreprise |
| `/entreprise/projets` | `CompanyProjectsPage` | Entreprise |
| `/entreprise/projets/nouveau` | `NewProjectPage` | Entreprise |
| `/entreprise/projets/:id` | `CompanyProjectPage` | Entreprise |
| `…/:id/presentation`, `…/:id/financement`, `…/:id/publier` | Étapes d'un brouillon | Entreprise |
| `/verifications` | `VerificationsPage`, état dans `?etat=` | Vérifications |
| `/verifications/:id` | `VerificationPage` | Vérifications |
| `/compte` | `AccountPage` | Compte |
| `/compte/profil` | `InvestorProfilePage` | Compte |
| `/connexion` | `LoginPage`, sans la barre | Aucune |
| `/inscription` | `RegistrationPage`, sans la barre | Aucune |
| Autre adresse | `NotFoundPage` | Aucune |

- Les adresses sont en français, car l'utilisateur les voit ; les noms des routes sont en anglais.
- Toute nouvelle route donne son `meta.title` (titre de l'onglet du navigateur) et, si elle appartient à une entrée de la barre, sa `meta.section`.
- Une route exige d'être connecté, sauf si `meta.access` vaut `visitor` (avant la connexion) ou `everyone`. `meta.role` la réserve à un rôle ; les autres rôles vont sur leur première page.
- Chaque page a un seul `<h1>`. Elle est chargée à sa première ouverture, sauf `ProjectsPage`, chargée au démarrage.
- Après un changement de page, `App.vue` place le focus sur `<main>`, pour les lecteurs d'écran.
- Le serveur de production devra renvoyer `index.html` pour toutes ces adresses (DO-10).

## Structure

| Dossier de `frontend/src/` | Contenu |
|---|---|
| `components/` | Composants réutilisables |
| `pages/` | Écrans de l'application |
| `router/` | Adresses, pages et accès |
| `composables/` | Logique partagée entre composants |
| `services/` | Appels à l'API |
| `projects/` | Liste, filtres et demandes sur les projets |
| `portfolio/` | Demandes et investissements de la personne |
| `company-projects/` | Projets vus par leur entreprise |
| `company/` | Profil de l'entreprise et sa vérification |
| `texts/` | Noms français des valeurs de l'API, montants, taux et durées |
| `stores/` | État partagé |
| `types/` | Types de l'API, générés : ne pas modifier `api.ts` à la main |

Dans le code, `@/` désigne `src/`.

## Appels à l'API

Toujours passer par `src/services/api.ts`, par exemple `await send(api.GET('/api/v1/projects/{id}', { params: { path: { id } } }))`. Les adresses, les envois et les réponses sont vérifiés par TypeScript.

- `send` renvoie le contenu, ou lance une `ApiError` avec `code` (pour réagir), `message` (en français, à afficher) et `fields` (message de chaque champ invalide).
- Codes ajoutés par le frontend : `offline` si le serveur ne répond pas, `unexpected` si l'erreur ne vient pas de l'API.
- Le jeton CSRF est ajouté tout seul. S'il a expiré, la demande est renvoyée une fois.
- Après un changement de l'API, un test échoue : lancer `npm run generate:api`, puis corriger les erreurs de types.
- Le navigateur appelle l'API à la même adresse que l'application. En développement, Vite transmet `/api` au backend sur le port 8081. En production, le serveur devra faire de même (DO-10). Aucune variable d'environnement n'est donc nécessaire.
- `openapi-typescript` n'annonce pas encore TypeScript 6 : `overrides` dans `package.json` le permet. À retirer quand il l'annoncera.

## Compte connecté

- `useSession` (`stores/session.ts`) contient le compte, chargé une seule fois au démarrage.
- Un visiteur arrive sur la connexion, puis revient à la page demandée (`?retour=`). `returnPath` n'accepte qu'un chemin de l'application.
- L'inscription demande « Je veux investir » ou « Je cherche un financement », puis connecte la personne.
- Si la session expire, `send` le signale et l'application demande de se reconnecter.
- Formulaires : `useSubmit` suit l'envoi, son erreur, et empêche un double envoi. `useInvalidFieldFocus` place le curseur sur le premier champ refusé.
- Accepter après confirmation ou refuser avec un motif : `useAnswer`, commun aux paiements, aux demandes reçues et aux vérifications.
- Lectures : `useLoad` avec `LoadingState`, qui affiche le chargement, ou l'erreur et « Réessayer ». Liste longue : `usePagedList`, avec « Voir plus ».
- Aides des tests : `src/__tests__/form.ts` (`field`, `click`, `submit`, `value`).
- Dans les tests, `src/__tests__/open.ts` ouvre l'application avec un faux serveur : `fakeServer('INVESTOR')`, puis `open('/projets')`.

## Liste des projets

- Les filtres sont dans l'adresse (`secteur`, `region`, `min`, `max`, `duree`, `remboursement`). `readFilters` ignore les valeurs inconnues.
- `App.vue` garde `ProjectsPage` en mémoire : en revenant d'une autre page, la liste et sa position sont conservées. Elle est rechargée après cinq minutes.
- Afficher les valeurs avec `texts/labels.ts` et `texts/format.ts`, jamais le code de l'API.
- La part financée est arrondie vers le bas : « 100 % » seulement quand il ne reste rien.
- Une page dont le titre vient des données, comme `ProjectPage`, met elle-même à jour `document.title`.

## Demande d'investissement

- Trois étapes dans `InvestPage` : montant, récapitulatif, demande envoyée. Sans profil d'investisseur, la personne remplit d'abord `/compte/profil`, puis revient.
- `projects/checkAmount.ts` reprend les règles du backend pour les limites et l'intérêt prévu. Les changer des deux côtés. Le backend décide toujours.
- Garder le texte qui précise que l'argent est versé directement à l'entreprise et que le remboursement n'est pas garanti. À faire relire par le juriste (JU-01).

## Portefeuille

- Sans profil d'investisseur, l'API répond 404 `investor-not-found` : afficher un portefeuille vide, pas une erreur.
- Ne jamais présenter l'argent attendu comme un gain : il est « sans garantie » (ADR-0018).
- « Mes demandes » est au-dessus des investissements et montre les cinq dernières. Une action qu'on ne peut pas défaire demande une confirmation, et le curseur arrive sur le choix sans conséquence.
- Un projet qui n'est plus proposé garde son nom, sans lien.
- `PaymentsPage` montre les versements (« J'ai bien versé cette somme ») et les remboursements (« J'ai bien reçu cette somme »). Les deux partagent `PaymentList` et `PaymentCard` ; leurs textes et leurs routes sont dans `portfolio/payments.ts`.
- Une confirmation est définitive, donc vérifiée avant l'envoi. Un paiement contesté peut encore être confirmé, ou son motif changé (ADR-0016).
- « À confirmer » compte l'argent déclaré et l'argent contesté (`unconfirmed`).
- L'API ne lit pas une demande seule : `PaymentsPage` cherche le nom du projet parmi les cent dernières demandes. Au-delà, seul ce nom manque.

## Espace de l'entreprise

- `/entreprise` est la page privée de l'entreprise connectée. `/entreprises/:id` est la présentation vue par les investisseurs.
- `CompanyFacts` sépare ce que voient les investisseurs du reste (ADR-0006). Il contient des données privées : ne jamais l'utiliser pour un investisseur.
- `checkForm` contrôle seulement ce que l'API ne peut pas expliquer : un choix absent ou un nombre illisible. Les autres règles restent au backend.
- Avant de modifier un profil vérifié, la page prévient qu'un changement d'identité relance la vérification (ADR-0007).

## Projets de l'entreprise

- Le montant recherché n'est pas saisi : c'est le total des dépenses, car le backend exige l'égalité (ADR-0011).
- Écrire que l'intérêt porte sur toute la durée du prêt, pas par an.
- `useDraft` renvoie vers la page du projet s'il n'est plus un brouillon, car il est alors figé (ADR-0010).
- Publier passe par un récapitulatif. Retirer demande une confirmation.
- Les demandes reçues sont sur la page du projet. Le téléphone et l'e-mail viennent de l'API après l'accord seulement (ADR-0015). Un projet retiré ne permet plus que le refus.
- `ProjectTerms` est commun à l'investisseur et à l'entreprise.

## Vérification des entreprises

- Une décision envoie la `version` du dossier affiché. Si l'API répond `company-changed` ou `decision-already-taken`, la page l'explique et relit le dossier (ADR-0007).
- L'entreprise lit le motif du refus sur `/entreprise`. Aucun e-mail n'est envoyé.

## Styles et composants

Règles : [ADR-0019](../decisions/ADR-0019-frontend-style.md). Pour voir les couleurs et les composants : `npm run dev`, puis http://localhost:5173/styleguide.html. Cette page n'est pas dans l'application construite.

| Composant | Usage |
|---|---|
| `AppButton` | Bouton `primary` ou `secondary`. `loading` le bloque pendant un envoi |
| `TextField` | Champ avec nom, aide et erreur. `type`, `autocomplete` ou `required` vont à la zone de saisie |
| `PasswordField` | Mot de passe, avec une case pour l'afficher |
| `RadioField` | Un choix parmi quelques-uns, tous visibles |
| `SelectField` | Liste de choix, avec un premier choix vide facultatif |
| `TextAreaField` | Texte long, avec nom et erreur |
| `LoadingState` | Chargement ou erreur d'une lecture |
| `AlertMessage` | Message `info`, `success` ou `error`, lu par les lecteurs d'écran |

- Utiliser seulement les couleurs de `src/styles/main.css`, par exemple `bg-leaf`. Une classe comme `bg-green-500` n'a aucun effet.
- Écrire les classes en entier : Tailwind ne trouve pas un nom composé pendant l'exécution.
- Toute nouvelle association de texte et de fond s'ajoute à `contrast.spec.ts`.
- Boutons et champs : 48 px de haut au minimum, pour les doigts.
- Tout nouveau composant commun s'ajoute à `src/styleguide/StyleGuide.vue`.

## Tests

Développement en TDD : le test est écrit avant le code. Règles complètes dans [AGENTS.md](../../AGENTS.md). Les tests d'un dossier sont dans son sous-dossier `__tests__/`, avec des noms en `.spec.ts`. Ils utilisent Vitest, Vue Test Utils et un navigateur simulé (jsdom).

Les parcours complets sont testés dans `tests/e2e/`, à la racine du projet.

## Espaces

Une seule application Vue, avec des pages réservées selon le rôle : investisseur, entreprise ou administrateur. Le backend contrôle toujours les droits : masquer une page ne suffit pas.

Choix techniques : [ADR-0004](../decisions/ADR-0004-technical-choices.md).
