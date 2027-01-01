# ADR-0007 : Vérification des entreprises et compte administrateur

- Statut : accepté
- Date : 2027-01-01
- Tâche : BE-33

## Contexte

Une entreprise doit être vérifiée avant d'être visible par les investisseurs (ADR-0003, ADR-0006). Il faut aussi un moyen sûr de créer le premier administrateur, car ce rôle est interdit à l'inscription.

## Décision

### Statuts

| Statut | Passage à ce statut | Visible par les investisseurs |
|---|---|---|
| `PENDING` | Création du profil, nouvelle soumission ou changement d'identité | Non |
| `VERIFIED` | Un administrateur accepte | Oui |
| `REJECTED` | Un administrateur refuse, ou retire une entreprise vérifiée, avec un motif obligatoire | Non |

- Une entreprise refusée qui enregistre son profil le soumet à nouveau.
- Une entreprise vérifiée repasse en attente si elle change son nom, sa forme juridique, un numéro officiel, son responsable ou son site web. Les autres changements gardent le statut.
- L'administrateur envoie la `version` du dossier qu'il a lu. Si le dossier a changé entre-temps, sa décision est refusée (409 `company-changed`).
- La dernière décision enregistre l'administrateur et la date.

### Premier administrateur

Le backend le crée au démarrage à partir de `ADMIN_EMAIL` et `ADMIN_PASSWORD`. Un compte existant n'est jamais modifié ni promu.

## Raisons

- Sans nouvelle vérification, une entreprise acceptée pourrait ensuite prendre l'identité d'une autre.
- Sans la `version`, un administrateur pourrait accepter un contenu qu'il n'a jamais lu.

## Conséquences

- Seule la dernière décision est conservée, pas l'historique complet.
- Changer `ADMIN_PASSWORD` ne change pas le mot de passe d'un administrateur existant (voir BE-37).
- L'entreprise n'est pas prévenue par e-mail : elle voit son statut dans son profil.
