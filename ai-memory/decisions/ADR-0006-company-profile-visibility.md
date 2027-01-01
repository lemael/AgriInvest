# ADR-0006 : Profil d'entreprise et données visibles par les investisseurs

- Statut : accepté
- Date : 2027-01-01
- Décision couverte : D-13 (profil seulement)

## Contexte

Le profil d'une entreprise mélange des informations de présentation et des données privées. Les investisseurs ne doivent voir que les premières.

## Décision

### Un compte, une entreprise

Un compte `COMPANY` gère un seul profil d'entreprise. Plusieurs utilisateurs par entreprise pourront être ajoutés plus tard.

### Visibilité du profil

| Visible par les investisseurs | Privé |
|---|---|
| Nom, secteur, ville, région, date de création, nombre d'employés, superficie, site web | Numéro fiscal, numéro d'enregistrement, téléphone, e-mail, nom du responsable |

- Un profil n'est visible par les investisseurs qu'après sa vérification par un administrateur (BE-33). Avant, seule l'entreprise voit le sien.
- Une information absente de ce tableau (forme juridique, sous-secteur, pays) reste privée tant que sa visibilité n'est pas décidée.

## Raisons

- Un seul profil par compte simplifie les droits : l'entreprise est retrouvée par le compte connecté, jamais par un identifiant envoyé par le client.
- Les coordonnées restent privées pour limiter les contacts hors plateforme et protéger les données personnelles.

## Conséquences

- `CompanyProfile` et `CompanyDetails` contiennent des données privées : BE-33 doit créer un type distinct pour la vue des investisseurs.
- Exception : un investisseur voit toujours le nom d'une entreprise à qui il a prêté de l'argent ([ADR-0018](ADR-0018-portfolio.md)).
- La visibilité des résultats financiers et des indicateurs d'élevage reste à décider (D-14).
