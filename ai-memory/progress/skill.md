# Avancement

Dernière mise à jour : 2027-01-02

## Fait

- Structure des dossiers et mémoire IA
- Choix de la stack technique
- Description du produit et des parcours utilisateurs
- Méthode de développement (TDD) et structure cible
- Dépôt Git local, branche `main` (DO-01)
- Périmètre de la première version, modèle de financement et circuit des paiements (D-01, D-02, D-04)
- Choix techniques et pays de lancement (D-03, D-05 à D-10)
- Dépôt GitHub privé `lemael/AgriInvest`
- PostgreSQL local avec Docker Compose (DO-02)
- Projet Spring Boot et tests configurés (BE-01, BE-02)
- Migrations Flyway (BE-03)
- Tests du backend lancés par GitHub Actions (DO-06)
- Limites entre modules vérifiées par un test (BE-04)
- Gestion centralisée des erreurs (BE-05)
- Inscription par e-mail et mot de passe (BE-06)
- Connexion et déconnexion par session (BE-07)
- Contrôle d'accès par rôle et profil d'entreprise (BE-08, BE-09)
- Vérification des entreprises par un administrateur, vue des investisseurs et pagination (BE-33, BE-35)
- Espèces, races et élevages d'une entreprise (BE-12, BE-13)
- Lots d'animaux et mortalité (BE-14, BE-15)
- Production et ventes (BE-16, BE-17)
- Projets : brouillon, publication et retrait (BE-21)
- Besoin de financement d'un projet (BE-22)
- Catalogue des projets pour les investisseurs, avec filtres (BE-23)
- Profil d'investisseur (BE-24)
- Abonnements aux entreprises (BE-25)
- Demandes d'investissement, envoi et annulation (BE-28)
- Réponse de l'entreprise aux demandes et reste à financer (BE-29)
- Suivi des versements (BE-30)
- Prêts, échéancier et remboursements (BE-31)
- Portefeuille de l'investisseur (BE-32)
- Projet Vue 3 et tests de composants configurés (FE-01, FE-02)
- Tests du frontend lancés par GitHub Actions (DO-07)
- Styles et composants communs du frontend (FE-03)
- Navigation entre les écrans, encore sans données (FE-04)
- Documentation de l'API, comparée aux échanges réels par les tests (BE-34)
- Client de l'API du frontend et types générés (FE-05)
- Inscription, connexion et pages réservées selon le rôle (FE-06)
- Liste des projets à financer, avec filtres (FE-14)
- Détail d'un projet (FE-15)
- Profil d'investisseur et demande d'investissement (FE-16)
- Portefeuille : totaux et investissements (FE-18)
- Suivi et annulation des demandes d'investissement (FE-30)
- Versements et remboursements, à confirmer ou contester (FE-19)
- Profil de l'entreprise et état de sa vérification (FE-21)
- Vérification des entreprises par l'administrateur (FE-29)
- Projets de l'entreprise : brouillon, financement, publication et retrait (FE-22)
- Réponse de l'entreprise aux demandes d'investissement (FE-26)

## État actuel

Le backend permet de créer un compte, de se connecter et de se déconnecter. Une entreprise peut créer, modifier et consulter son profil. Un administrateur l'accepte ou le refuse, et les investisseurs voient les informations publiques des entreprises vérifiées. Une entreprise gère ses élevages, ses lots, leur mortalité, leur production et ses ventes, que les investisseurs ne voient pas. Si elle est vérifiée, elle peut publier un projet avec son besoin de financement ; les investisseurs le trouvent dans le catalogue, s'abonnent aux entreprises remplissent leur profil et demandent à investir, et l'entreprise accepte ou refuse leurs demandes. L'entreprise déclare les versements reçus, que l'investisseur confirme ou conteste. Elle clôture ensuite les versements, ce qui commence le prêt, puis déclare ses remboursements. L'investisseur suit ses prêts, ses retards et ses gains dans son portefeuille. Dans `frontend/`, on peut créer un compte, se connecter et se déconnecter. Un investisseur voit les projets à financer, peut les filtrer, lire leur détail, demander à investir et suivre ses demandes. Son portefeuille montre ses prêts, et il y confirme ou conteste les versements et remboursements déclarés. Une entreprise remplit son profil et voit l'état de sa vérification, avec le motif d'un refus. Elle prépare ses projets, les publie et peut les retirer. Elle accepte ou refuse les demandes reçues, mais ne peut pas encore déclarer les versements et remboursements à l'écran (FE-28). L'administrateur accepte ou refuse les entreprises. La présentation d'une entreprise aux investisseurs est encore vide. `infrastructure/` est vide.
