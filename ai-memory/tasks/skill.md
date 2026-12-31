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
- [ ] D-03 Pays de lancement, devise et cadre légal
- [x] D-04 Paiements : en dehors de la plateforme, [ADR-0003](../decisions/ADR-0003-first-version-scope.md)
- [ ] D-05 Modules du fil vidéo, du profil d'investisseur, des abonnements, des résultats financiers et du code commun
- [ ] D-06 Authentification : session ou jeton
- [ ] D-07 Outils backend proposés dans la fiche backend, tests compris
- [ ] D-08 Outils frontend : build, routage, état, composants, tests
- [ ] D-09 Application investisseurs : web mobile, PWA ou native
- [ ] D-10 Espace des entreprises : application séparée ou commune
- [ ] D-11 Stockage, conversion et diffusion des vidéos
- [ ] D-12 Hébergement et déploiement
- [ ] D-13 Données d'une entreprise visibles par les investisseurs

## Backend

### Socle

- [ ] BE-01 Initialiser le projet Spring Boot avec Maven et Java 21 **(D-07)**
- [ ] BE-02 Configurer les tests unitaires et les tests d'intégration sur PostgreSQL **(D-07)**
- [ ] BE-03 Configurer les migrations de base de données **(D-07)**
- [ ] BE-04 Ajouter le test qui vérifie les limites entre modules **(D-05, D-07)**
- [ ] BE-05 Mettre en place le format d'erreur, la pagination et la documentation de l'API **(D-05, D-07)**

### `auth`

- [ ] BE-06 Inscription comme entreprise ou investisseur
- [ ] BE-07 Connexion et déconnexion **(D-06)**
- [ ] BE-08 Rôles et contrôle d'accès aux données de chaque utilisateur

### `company`

- [ ] BE-09 Créer, modifier et consulter le profil d'entreprise
- [ ] BE-10 Photos et vidéos du profil **(D-11)**
- [ ] BE-11 Chiffres de vente et historique financier **(D-05, D-13)**
- [ ] BE-33 Vérification manuelle d'une entreprise par un administrateur avant publication

### `livestock`

- [ ] BE-12 Listes communes des espèces et des races
- [ ] BE-13 Élevages d'une entreprise (`LivestockFarm`)
- [ ] BE-14 Lots d'animaux (`AnimalBatch`)
- [ ] BE-15 Mortalité et effectif restant (`MortalityRecord`)
- [ ] BE-16 Production (`ProductionRecord`)
- [ ] BE-17 Ventes (`LivestockSale`)
- [ ] BE-18 Indicateurs de performance pour les investisseurs **(D-13)**

### `agriculture`

- [ ] BE-19 Définir les données agricoles. Reportée après la première version
- [ ] BE-20 Terrains, cultures, production et ventes, selon BE-19. Reportée après la première version

### `project`

- [ ] BE-21 Créer, modifier et publier un projet
- [ ] BE-22 Besoin de financement : montant, utilisation des fonds, conditions **(D-03)**
- [ ] BE-23 Catalogue des besoins de financement, avec filtres

### Fil vidéo et abonnements (module à définir)

- [ ] BE-24 Profil d'investisseur **(D-05)**
- [ ] BE-25 S'abonner à une entreprise et se désabonner **(D-05)**
- [ ] BE-26 Envoi et traitement des vidéos, 60 secondes maximum **(D-05, D-11)**
- [ ] BE-27 Fil de découverte, paginé par curseur **(D-05)**

### `investment`

- [ ] BE-28 Demander à investir dans un projet
- [ ] BE-29 Accepter ou refuser une demande
- [ ] BE-30 Suivi des investissements et historique des versements déclarés par l'entreprise et confirmés par l'investisseur
- [ ] BE-31 Remboursements déclarés par l'entreprise et confirmés par l'investisseur, et résultats
- [ ] BE-32 Portefeuille : entreprises suivies, investissements et résultats

## Frontend

### Socle

- [ ] FE-01 Initialiser le projet Vue 3 + TypeScript **(D-08, D-09)**
- [ ] FE-02 Configurer les tests de composants **(D-08)**
- [ ] FE-03 Définir les styles de base et les composants communs, mobile d'abord **(D-08)**
- [ ] FE-04 Navigation entre les quatre écrans **(D-08)**
- [ ] FE-05 Client de l'API et types TypeScript, avec gestion des erreurs
- [ ] FE-06 Inscription, connexion et protection des pages **(D-06)**

### 1. Découverte (Home)

- [ ] FE-07 Fil vidéo à défilement vertical
- [ ] FE-08 Lecture automatique, pause et chargement anticipé des vidéos
- [ ] FE-09 Bouton « S'abonner »
- [ ] FE-10 Bouton « Investir »

### 2. Profil entreprise

- [ ] FE-11 Présentation, photos et vidéos
- [ ] FE-12 Chiffres de vente et historique financier **(D-13)**
- [ ] FE-13 Projets disponibles

### 3. Investissements

- [ ] FE-14 Liste des besoins, avec filtres
- [ ] FE-15 Détail : montant recherché, utilisation des fonds, conditions de financement
- [ ] FE-16 Formulaire de demande d'investissement

### 4. Mon portefeuille

- [ ] FE-17 Entreprises suivies
- [ ] FE-18 Investissements réalisés
- [ ] FE-19 Historique des transactions et confirmation des versements et remboursements
- [ ] FE-20 Remboursements et résultats

### Espace des entreprises

- [ ] FE-21 Gérer le profil et les résultats financiers **(D-10)**
- [ ] FE-22 Gérer les projets et les besoins de financement **(D-10)**
- [ ] FE-23 Publier des vidéos **(D-10, D-11)**
- [ ] FE-24 Saisir les données d'élevage **(D-10)**
- [ ] FE-25 Saisir les données agricoles, selon BE-19. Reportée après la première version **(D-10)**
- [ ] FE-26 Traiter les demandes d'investissement **(D-10)**
- [ ] FE-28 Déclarer les versements et les remboursements **(D-10)**

### Administration

- [ ] FE-29 Vérifier les entreprises : accepter ou refuser leur publication

### Qualité

- [ ] FE-27 Accessibilité, petits écrans et connexions lentes

## DevOps

### Environnement local

- [x] DO-01 Initialiser le dépôt Git et le fichier `.gitignore`
- [ ] DO-02 Créer `docker-compose.yml` avec PostgreSQL
- [ ] DO-03 Fournir `backend/.env.example` et `frontend/.env.example`, sans secret
- [ ] DO-04 Documenter le lancement du projet dans `README.md`

### Intégration continue

- [ ] DO-05 Choisir la plateforme Git et protéger la branche principale
- [ ] DO-06 Lancer les tests et le build du backend à chaque changement
- [ ] DO-07 Lancer les tests, la vérification des types et le build du frontend à chaque changement
- [ ] DO-08 Lancer les tests de `tests/integration/` et `tests/e2e/`
- [ ] DO-09 Détecter les dépendances vulnérables et les secrets publiés par erreur

### Déploiement

- [ ] DO-10 Créer les images Docker du backend et du frontend
- [ ] DO-11 Mettre en place un environnement de préproduction **(D-12)**
- [ ] DO-12 Mettre en place la production avec HTTPS et nom de domaine **(D-03, D-12)**
- [ ] DO-13 Gérer les secrets de chaque environnement **(D-12)**
- [ ] DO-14 Automatiser le déploiement et le retour à la version précédente **(D-12)**
- [ ] DO-15 Mettre en place le stockage des vidéos **(D-11, D-12)**

### Exploitation

- [ ] DO-16 Sauvegarder PostgreSQL et tester la restauration **(D-12)**
- [ ] DO-17 Centraliser les journaux, surveiller l'application et envoyer des alertes **(D-12)**
