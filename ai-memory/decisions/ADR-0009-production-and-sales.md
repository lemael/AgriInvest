# ADR-0009 : Production et ventes d'un élevage

- Statut : accepté
- Date : 2027-01-01
- Tâches : BE-16, BE-17

## Décision

### Production, rattachée à un lot

| Type | Informations | Espèces |
|---|---|---|
| `EGGS` | Quantité en pièces, dont perdus ou cassés | Volailles |
| `MILK` | Quantité en litres, dont perdus, et qualité | Bovins, chèvres, moutons |
| `WEIGHING` (pesée) | Poids moyen et nombre d'animaux prêts à vendre | Toutes |

### Ventes, rattachées à un élevage

- **Animaux** (`ANIMALS`) : le lot est obligatoire et son effectif diminue.
- **Produits** (`EGGS`, `MILK`) : sans lot, et sans effet sur l'effectif.
- Le chiffre d'affaires est calculé : quantité multipliée par prix unitaire, arrondi au franc.
- Un lot vide est `SOLD` si au moins un animal a été vendu, sinon `DEAD`.

### Corrections

Une production ou une vente peut être annulée, jamais effacée, comme la mortalité ([ADR-0008](ADR-0008-animal-count.md)).

## Conséquences

- La quantité d'œufs ou de lait vendue n'est pas limitée par la production déclarée : il peut y avoir un stock ancien ou une production non saisie. Un écart est à examiner avant de montrer ces ventes aux investisseurs (D-14).
- L'espèce d'un lot qui a une production ou des ventes actives ne peut plus changer.
- Le poids moyen du lot est celui saisi dans sa fiche ; les pesées ne le modifient pas. BE-18 utilise les pesées pour calculer la croissance.
- Portées et naissances relèvent de la reproduction, reportée après la première version (ADR-0003).
- Coût de production et marge restent à calculer, quand les dépenses seront saisies.
