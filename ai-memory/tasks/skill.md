# Tâches

## Règles

- `[ ]` à faire, `[~]` en cours, `[x]` terminée. Une tâche bloquée porte la mention « Bloquée : raison ».
- Chaque liste est dans l'ordre conseillé. Citer l'identifiant de la tâche (`BE-05`) dans l'historique.
- TDD : chaque tâche de code commence par un test qui échoue et se termine quand tous les tests passent. Voir [AGENTS.md](../../AGENTS.md).
- Une branche Git par tâche complexe, nommée avec son identifiant : `feature/BE-14-animal-batch`. Voir [AGENTS.md](../../AGENTS.md).
- **(D-xx)** : la décision indiquée doit être prise avant de commencer la tâche.

## Décisions à prendre

- [x] Décrire le but, les utilisateurs et les fonctionnalités d'AgriInvest
- [x] D-01 Périmètre de la première version : [ADR-0003](../decisions/ADR-0003-first-version-scope.md)
- [x] D-02 Modèle de financement : prêt seul, [ADR-0003](../decisions/ADR-0003-first-version-scope.md)
- [x] D-03 Pays de lancement : Cameroun, devise XAF, [ADR-0005](../decisions/ADR-0005-launch-country-cameroon.md)
- [x] D-04 Paiements : en dehors de la plateforme, [ADR-0003](../decisions/ADR-0003-first-version-scope.md)
- [x] D-05 Modules : ajout de `feed`, `investor` et `shared` ; résultats financiers dans `company`, [ADR-0004](../decisions/ADR-0004-technical-choices.md)
- [x] D-06 Authentification : session avec cookie sécurisé, [ADR-0004](../decisions/ADR-0004-technical-choices.md)
- [x] D-07 Outils backend, [ADR-0004](../decisions/ADR-0004-technical-choices.md)
- [x] D-08 Outils frontend, [ADR-0004](../decisions/ADR-0004-technical-choices.md)
- [x] D-09 Application investisseurs : PWA, [ADR-0004](../decisions/ADR-0004-technical-choices.md)
- [x] D-10 Espace des entreprises : même application Vue, [ADR-0004](../decisions/ADR-0004-technical-choices.md)
- [ ] D-11 Stockage, conversion et diffusion des vidéos
- [ ] D-12 Hébergement et déploiement
- [x] D-13 Profil d'une entreprise : informations visibles par les investisseurs, [ADR-0006](../decisions/ADR-0006-company-profile-visibility.md)
- [ ] D-14 Résultats financiers et indicateurs d'élevage visibles par les investisseurs

## Juridique

À traiter avec un juriste, avant toute ouverture au public. Contexte : [ADR-0005](../decisions/ADR-0005-launch-country-cameroon.md).

- [ ] JU-01 Faire confirmer si AgriInvest doit obtenir l'agrément de la COSUMAF et l'avis de la COBAC, et vérifier les limites légales des taux d'intérêt (ADR-0011) et les règles pour les investisseurs de l'étranger (ADR-0013)
- [ ] JU-02 Vérifier les obligations de la loi camerounaise sur les données personnelles
- [ ] JU-03 Faire rédiger les conditions d'utilisation, la politique de confidentialité et le modèle de contrat de prêt : retards, pénalités, remboursement anticipé et désaccords (ADR-0016, ADR-0017)

## Backend

### Socle

- [x] BE-01 Initialiser le projet Spring Boot avec Maven et Java 21
- [x] BE-02 Configurer les tests unitaires et les tests d'intégration sur PostgreSQL
- [x] BE-03 Configurer les migrations de base de données
- [x] BE-04 Ajouter le test qui vérifie les limites entre modules
- [x] BE-05 Mettre en place la gestion des erreurs (`shared/exception/`)
- [x] BE-34 Mettre en place la documentation de l'API
- [x] BE-35 Mettre en place la pagination, avec la première liste (BE-33)

### `auth`

- [x] BE-06 Inscription comme entreprise ou investisseur, par e-mail et mot de passe
- [x] BE-07 Connexion et déconnexion
- [x] BE-08 Rôles et contrôle d'accès aux données de chaque utilisateur
- [ ] BE-36 Limiter le nombre d'essais d'inscription et de connexion, avant toute ouverture au public
- [ ] BE-37 Vérifier l'adresse e-mail et permettre de réinitialiser le mot de passe (service d'envoi d'e-mails à choisir)

### `company`

- [x] BE-09 Créer, modifier et consulter le profil d'entreprise
- [ ] BE-10 Photos et vidéos du profil **(D-11)**
- [ ] BE-11 Chiffres de vente et historique financier **(D-14)**
- [x] BE-33 Vérification manuelle d'une entreprise par un administrateur avant publication, et profil visible par les investisseurs (ADR-0006)

### `livestock`

- [x] BE-12 Listes communes des espèces et des races
- [x] BE-13 Élevages d'une entreprise (`LivestockFarm`)
- [x] BE-14 Lots d'animaux (`AnimalBatch`)
- [x] BE-15 Mortalité et effectif restant (`MortalityRecord`)
- [x] BE-16 Production (`ProductionRecord`)
- [x] BE-17 Ventes (`LivestockSale`), retirées de l'effectif du lot (ADR-0008)
- [ ] BE-18 Indicateurs de performance pour les investisseurs **(D-14)**

### `agriculture`

- [ ] BE-19 Définir les données agricoles. Reportée après la première version
- [ ] BE-20 Terrains, cultures, production et ventes, selon BE-19. Reportée après la première version

### `project`

- [x] BE-21 Créer, modifier et publier un projet
- [x] BE-22 Besoin de financement : montant, utilisation des fonds, conditions ; obligatoire pour publier un projet (ADR-0010)
- [x] BE-23 Catalogue des besoins de financement, avec filtres ; seulement les projets publiés d'entreprises vérifiées (ADR-0010)

### `investor` et `feed`

- [x] BE-24 Profil d'investisseur
- [x] BE-25 S'abonner à une entreprise et se désabonner ; abonnés anonymes (ADR-0013)
- [ ] BE-26 Envoi et traitement des vidéos, 60 secondes maximum **(D-11)**
- [ ] BE-27 Fil de découverte, paginé par curseur

### `investment`

- [x] BE-28 Demander à investir dans un projet ; profil d'investisseur obligatoire (ADR-0013)
- [x] BE-29 Accepter ou refuser une demande, et reste à financer d'un projet (ADR-0014)
- [x] BE-30 Suivi des investissements et historique des versements déclarés par l'entreprise et confirmés par l'investisseur ; cas d'un versement jamais reçu (ADR-0016)
- [x] BE-31 Remboursements déclarés par l'entreprise et confirmés par l'investisseur, et résultats
- [x] BE-32 Portefeuille : entreprises suivies, investissements et résultats

## Frontend

### Socle

- [x] FE-01 Initialiser le projet Vue 3 + TypeScript
- [x] FE-02 Configurer les tests de composants
- [x] FE-03 Définir les styles de base et les composants communs, mobile d'abord
- [x] FE-04 Navigation entre les quatre écrans ; le catalogue s'ouvre en premier tant que les vidéos ne sont pas prêtes (D-11)
- [x] FE-05 Client de l'API et types TypeScript générés depuis sa documentation (après BE-34), avec gestion des erreurs
- [x] FE-06 Inscription, connexion et protection des pages

### 1. Découverte (Home)

- [ ] FE-07 Fil vidéo à défilement vertical
- [ ] FE-08 Lecture automatique, pause et chargement anticipé des vidéos
- [ ] FE-09 Bouton « S'abonner »
- [ ] FE-10 Bouton « Investir »

### 2. Profil entreprise

- [ ] FE-11 Présentation, photos et vidéos
- [ ] FE-12 Chiffres de vente et historique financier **(D-14)**
- [ ] FE-13 Projets disponibles

### 3. Investissements

- [x] FE-14 Liste des besoins, avec filtres
- [x] FE-15 Détail : montant recherché, utilisation des fonds, conditions de financement
- [x] FE-16 Formulaire de demande d'investissement

### 4. Mon portefeuille

- [ ] FE-17 Entreprises suivies
- [x] FE-18 Investissements réalisés
- [x] FE-19 Historique des transactions et confirmation des versements et remboursements
- [ ] FE-20 Remboursements et résultats
- [x] FE-30 Suivre ses demandes d'investissement et annuler celles en attente

### Espace des entreprises

- [x] FE-21 Gérer le profil de l'entreprise
- [ ] FE-31 Saisir les résultats financiers, séparée de FE-21 car elle attend BE-11 **(D-14)**
- [x] FE-22 Gérer les projets et les besoins de financement
- [ ] FE-23 Publier des vidéos **(D-11)**
- [ ] FE-24 Saisir les données d'élevage
- [ ] FE-25 Saisir les données agricoles, selon BE-19. Reportée après la première version
- [x] FE-26 Traiter les demandes d'investissement
- [ ] FE-28 Déclarer les versements et les remboursements

### Administration

- [x] FE-29 Vérifier les entreprises : accepter ou refuser leur publication

### Qualité

- [ ] FE-27 Accessibilité, petits écrans et connexions lentes

## DevOps

### Environnement local

- [x] DO-01 Initialiser le dépôt Git et le fichier `.gitignore`
- [x] DO-02 Créer `docker-compose.yml` avec PostgreSQL
- [ ] DO-03 Fournir `frontend/.env.example`, sans secret (`backend/.env.example` créé avec DO-02)
- [ ] DO-04 Documenter le lancement du projet dans `README.md`

### Intégration continue

- [ ] DO-05 Choisir la plateforme Git et protéger la branche principale
- [x] DO-06 Lancer les tests et le build du backend à chaque changement
- [x] DO-07 Lancer les tests, la vérification des types et le build du frontend à chaque changement
- [ ] DO-08 Lancer les tests de `tests/integration/` et `tests/e2e/`
- [ ] DO-09 Détecter les dépendances vulnérables et les secrets publiés par erreur

### Déploiement

- [ ] DO-10 Créer les images Docker du backend et du frontend
- [ ] DO-11 Mettre en place un environnement de préproduction **(D-12)**
- [ ] DO-12 Mettre en place la production avec HTTPS et nom de domaine. Ouverture au public bloquée par JU-01 et JU-02 **(D-12)**
- [ ] DO-13 Gérer les secrets de chaque environnement **(D-12)**
- [ ] DO-14 Automatiser le déploiement et le retour à la version précédente **(D-12)**
- [ ] DO-15 Mettre en place le stockage des vidéos **(D-11, D-12)**

### Exploitation

- [ ] DO-16 Sauvegarder PostgreSQL et tester la restauration **(D-12)**
- [ ] DO-17 Centraliser les journaux, surveiller l'application et envoyer des alertes **(D-12)**
