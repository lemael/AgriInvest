# ADR-0011 : Besoin de financement d'un projet

- Statut : accepté
- Date : 2027-01-01
- Tâche : BE-22

## Décision

Un projet a un seul besoin de financement, sous forme de prêt (ADR-0003). Il est obligatoire pour publier, et figé ensuite ([ADR-0010](ADR-0010-project-publication.md)).

| Information | Règle |
|---|---|
| Montant recherché | En XAF, sans décimales |
| Montant minimum par investisseur | Inférieur ou égal au montant recherché |
| Taux d'intérêt | **Total sur la durée du prêt**, pas annuel. De 0 à 100 %, deux décimales |
| Durée | De 1 à 120 mois |
| Mode de remboursement | `AT_END` (en une fois à la fin) ou `MONTHLY` (chaque mois) |
| Utilisation des fonds | De 1 à 50 dépenses, dont le total est égal au montant recherché |

Le total à rembourser est calculé : montant plus intérêts, arrondi au franc. Exemple : 1 000 000 à 10 % donnent 1 100 000 FCFA, quelle que soit la durée.

## Conséquences

- L'interface doit toujours écrire « taux total sur la durée du prêt » : un investisseur pourrait le prendre pour un taux annuel.
- Les limites de 100 % et 120 mois sont techniques, pas légales. Les limites légales de taux au Cameroun sont à vérifier avec un juriste (JU-01).
- Reste à financer inférieur au montant minimum : voir [ADR-0014](ADR-0014-investment-requests.md).
- BE-31 doit définir l'échéancier des remboursements mensuels et l'arrondi de chaque échéance.
