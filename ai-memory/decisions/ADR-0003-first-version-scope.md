# ADR-0003 : Périmètre de la première version

- Statut : accepté
- Date : 2026-12-31
- Décisions couvertes : D-01 (périmètre), D-02 (modèle de financement), D-04 (paiements)

## Contexte

AgriInvest couvre un domaine large : fil vidéo, gestion d'élevage et d'agriculture, projets, investissements. Tout construire d'un coup retarderait les premiers retours d'utilisateurs. Les premières entreprises visées sont surtout des éleveurs.

## Objectif

Prouver un seul parcours : **un investisseur découvre une entreprise en vidéo, demande à investir, puis suit le résultat**.

## Décision

### D-01 : inclus dans la première version

| Domaine | Contenu |
|---|---|
| Comptes | Inscription et connexion, comme entreprise ou investisseur |
| Entreprise | Profil, photos, chiffres de vente et historique financier saisis par l'entreprise |
| Vérification | Contrôle manuel de chaque entreprise par un administrateur avant publication |
| Fil vidéo | Vidéos verticales de 60 secondes maximum, boutons « S'abonner » et « Investir » |
| Projets | Montant recherché, utilisation des fonds, conditions, catalogue avec filtres simples |
| Investissement | Demande envoyée par l'investisseur, acceptée ou refusée par l'entreprise |
| Portefeuille | Entreprises suivies, investissements, versements et remboursements |
| Élevage | Lots, mortalité, production et ventes |

### D-01 : reporté

- Paiement dans la plateforme
- Données agricoles détaillées : parcelles, cultures, récoltes
- Alimentation, santé et reproduction des animaux
- Commentaires et messagerie
- Recommandations personnalisées
- Applications natives

Une entreprise agricole peut quand même s'inscrire, publier et chercher un financement, sans suivi de ses parcelles et de ses récoltes.

### D-02 : prêt seul

L'investisseur prête un montant, que l'entreprise rembourse selon les conditions du projet. Pas de prise de parts.

### D-04 : paiements en dehors de la plateforme

- Le bouton « Investir » envoie une demande et ne prélève aucun argent.
- L'entreprise déclare les versements reçus et les remboursements effectués.
- L'investisseur confirme chaque opération.

## Raisons

- **Élevage d'abord** : les premières entreprises sont surtout des éleveurs, et cela évite de construire deux modules de suivi à la fois.
- **Prêt seul** : l'écran « Mon portefeuille » prévoit des remboursements, et un seul modèle simplifie les données et les règles.
- **Paiements hors plateforme** : le paiement intégré est la partie la plus réglementée.
- **Vérification des entreprises** : sans elle, une fausse entreprise pourrait solliciter des investisseurs.

## Conséquences

- Les montants suivis dépendent des déclarations des deux parties : une opération non confirmée doit être affichée comme telle.
- Un administrateur doit être disponible pour vérifier les entreprises.
- Mettre en relation prêteurs et entreprises peut être réglementé même sans paiement intégré. À vérifier dans le pays de lancement (D-03) avant l'ouverture au public.
- Le module `agriculture` reste prévu, mais n'est pas développé dans la première version.
