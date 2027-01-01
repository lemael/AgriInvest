# ADR-0008 : Effectif des lots et déclarations de mortalité

- Statut : accepté
- Date : 2027-01-01
- Tâches : BE-14, BE-15

## Contexte

Les performances d'un élevage doivent être crédibles pour un investisseur. Un effectif saisi librement pourrait contredire les morts et les ventes déclarées.

## Décision

- **Effectif calculé** : nombre initial moins les morts déclarées, puis moins les ventes (BE-17). Il n'est jamais saisi ni enregistré.
- **Déclaration annulée, jamais effacée** : elle reste visible avec sa date d'annulation et ne compte plus. Pour corriger une erreur, annuler puis déclarer à nouveau.
- Seule la cause confirmée peut être ajoutée ou changée après la déclaration.
- Le statut d'un lot sans survivant est `DEAD`. Sinon, c'est l'étape choisie par l'entreprise : `GROWING` ou `BREEDING`.

## Conséquences

- Toute opération qui change l'effectif bloque d'abord le lot dans la base (`AnimalBatchService.lock`), pour que deux déclarations simultanées ne dépassent pas le nombre d'animaux.
- Le nombre initial et la date d'arrivée restent modifiables, mais doivent rester cohérents avec les morts déclarées. Ces changements ne laissent pas d'historique.
- Les ventes et le statut `SOLD` sont ajoutés par l'[ADR-0009](ADR-0009-production-and-sales.md).
