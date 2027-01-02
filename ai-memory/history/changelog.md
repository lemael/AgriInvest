# Historique

## 2027-01-02

- FE-26 : l'entreprise voit les demandes reçues sur la page du projet, les accepte ou les refuse avec un motif
- FE-22 : l'entreprise crée un projet, indique son financement, le publie après un récapitulatif, et peut le retirer
- FE-29 : l'administrateur voit les dossiers des entreprises, les accepte, les refuse avec un motif ou retire une vérification
- FE-21 : espace « Entreprise » avec l'état de la vérification, et formulaire du profil. Chaque rôle arrive sur sa propre page. Les résultats financiers deviennent FE-31, car ils attendent D-14
- FE-19 : page des versements et remboursements de chaque investissement, à confirmer ou contester avec un motif
- FE-30 : rubrique « Mes demandes » dans le portefeuille, avec annulation après confirmation
- FE-18 : portefeuille avec totaux, état de chaque prêt et prochaine échéance
- FE-16 : demande d'investissement avec récapitulatif ; le profil d'investisseur est demandé avant la première
- FE-15 : détail d'un projet, avec montants, part financée, conditions et utilisation des fonds
- FE-14 : liste des projets en cartes, bouton « Voir plus » et filtres gardés dans l'adresse de la page
- FE-06 : inscription, connexion, déconnexion et pages réservées selon le rôle ; les projets ne se voient qu'après connexion
- FE-05 : client de l'API avec openapi-fetch, types générés depuis `backend/openapi.json` et erreurs communes
- Correction BE-34 : la documentation ne décrit plus le compte connecté comme un paramètre des routes

## 2027-01-01

- D-13 : un compte par entreprise et informations du profil visibles par les investisseurs (ADR-0006) ; la visibilité des résultats financiers et des indicateurs devient D-14
- BE-08 : contrôle d'accès par rôle avec `@PreAuthorize`
- BE-09 : profil d'entreprise, module `company` et table `company`
- BE-33 : vérification des entreprises, premier compte administrateur et profil visible par les investisseurs (ADR-0007)
- BE-35 : pagination commune `PageResponse`, avec la liste des dossiers à vérifier
- BE-12 : listes communes des espèces et des races, module `livestock`
- BE-13 : élevages d'une entreprise ; le type d'élevage est déduit des espèces
- BE-14 : lots d'animaux, avec un effectif calculé (ADR-0008)
- BE-15 : déclarations de mortalité, annulables mais jamais effacées
- Date du jour calculée à l'heure du Cameroun dans tout le backend
- BE-16 : production d'un lot, œufs, lait et pesées (ADR-0009)
- BE-17 : ventes d'animaux, retirées de l'effectif, et ventes de produits (ADR-0009)
- Le code d'erreur `death-before-arrival` devient `date-before-arrival`, commun à toutes les dates d'un lot
- BE-21 : projets d'une entreprise, module `project` ; un projet publié est figé (ADR-0010)
- BE-22 : besoin de financement, obligatoire pour publier (ADR-0011)
- BE-23 : catalogue des projets avec filtres (ADR-0012)
- La région d'une entreprise devient une valeur de la liste des dix régions du Cameroun
- Correction : l'erreur d'un paramètre d'URL illisible ne répète plus la valeur reçue
- BE-24 : profil d'investisseur, module `investor` ; demandé seulement pour investir (ADR-0013)
- BE-25 : abonnements aux entreprises ; une entreprise ne voit que son nombre d'abonnés (ADR-0013)
- BE-28 : demandes d'investissement, module `investment` ; une seule en attente par projet, sans réservation (ADR-0014)
- BE-29 : l'entreprise accepte ou refuse une demande ; reste à financer calculé, et projet entièrement financé retiré de la liste du catalogue (ADR-0015)
- BE-30 : versements déclarés par l'entreprise et confirmés ou contestés par l'investisseur ; une demande jamais versée rend son montant au projet (ADR-0016)
- BE-31 : prêt créé à la clôture des versements, échéancier, remboursements et retards (ADR-0017)
- BE-32 : portefeuille de l'investisseur, avec totaux et liste de ses investissements (ADR-0018)
- FE-01 et FE-02 : projet Vue 3 + TypeScript avec Vite, et tests de composants avec Vitest
- DO-07 : tests, types et build du frontend sur chaque pull request avec GitHub Actions
- FE-03 : couleurs, bouton, champ de saisie et message communs, avec Tailwind CSS ; interface en français seul (ADR-0019)
- FE-04 : navigation avec Vue Router et barre du bas à trois entrées
- BE-34 : documentation de l'API avec springdoc, visible seulement en développement, et fichier `backend/openapi.json` (ADR-0020)
- Décisions : le catalogue est le premier écran en attendant les vidéos, et les types TypeScript seront générés depuis la documentation de l'API

## 2026-12-31

- Création de la structure du projet et de la mémoire IA
- Ajout de `AGENTS.md` et de l'index `ai-memory/README.md`
- Choix de la stack : Vue 3 + TypeScript, Spring Boot + Java 21, PostgreSQL (ADR-0001)
- Description du produit dans le `README.md` du projet
- Précisions : application destinée aux investisseurs, fil vidéo vertical, catalogue des besoins de financement
- Définition des quatre écrans de l'application investisseurs dans `frontend/skill.md`
- Description des entités Entreprise et Investisseur dans `database/skill.md`
- Ajout des données d'élevage (proposition) dans `database/skill.md`
- Remplacement de cette proposition par la structure d'élevage détaillée : informations, indicateurs, entités et niveaux d'information
- Validation du modèle d'élevage : rattachement à l'entreprise, listes communes d'espèces et de races, périmètre de la première version
- Convention : anglais dans le code et la base, français dans l'interface
- Backend défini comme monolithe modulaire (ADR-0002) ; fiche backend complétée
- Adoption du TDD pour tout le projet
- Structure cible définie ; modules backend : `auth`, `company`, `livestock`, `agriculture`, `project`, `investment`
- Liste des tâches backend, frontend et DevOps dans `tasks/skill.md`
- Règle Git : une branche par tâche complexe, aucun travail poussé directement sur `main`
- DO-01 : dépôt Git local initialisé avec `.gitignore`
- Règles des variables d'environnement (`.env`) dans `architecture/skill.md`
- D-01, D-02 et D-04 : périmètre de la première version, prêt seul, paiements hors plateforme (ADR-0003)
- Nouvelles tâches BE-33, FE-28 et FE-29 ; tâches agricoles BE-19, BE-20 et FE-25 reportées
- D-05 à D-10 : modules, authentification, outils, PWA et application unique (ADR-0004)
- D-03 : lancement au Cameroun (ADR-0005) ; nouvelles tâches juridiques JU-01 à JU-03
- Dépôt GitHub privé créé
- DO-02 : PostgreSQL 18 en local avec `docker-compose.yml`
- BE-01 et BE-02 : projet Spring Boot 4.2.1, tests unitaires et tests d'intégration sur PostgreSQL
- Gestion des erreurs centralisée dans `shared/exception/` (architecture)
- BE-03 : migrations Flyway, avec une première migration sans table métier
- DO-06 : tests et build du backend sur chaque pull request avec GitHub Actions
- BE-04 : module `shared` et test des limites entre modules avec Spring Modulith
- BE-05 : gestion des erreurs dans `shared/exception/` ; documentation de l'API et pagination séparées en BE-34 et BE-35
- BE-06 : inscription par e-mail et mot de passe, module `auth` et table `account` ; nouvelles tâches BE-36 et BE-37
- BE-07 : connexion et déconnexion par session, protection CSRF
