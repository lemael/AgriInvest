# ADR-0016 : Suivi des versements

- Statut : accepté
- Date : 2027-01-01
- Tâche : BE-30

## Décision

L'argent est versé hors de la plateforme (ADR-0003). L'entreprise déclare chaque somme reçue et l'investisseur répond.

| Statut du versement | Signification | Suite possible |
|---|---|---|
| `DECLARED` | Attend la réponse de l'investisseur | Confirmer, contester, annuler |
| `DISPUTED` | Contesté avec un motif | Confirmer, contester à nouveau, annuler |
| `CONFIRMED` | Reconnu par les deux | Aucune |
| `CANCELLED` | Annulé par l'entreprise | Aucune |

- **Plusieurs versements** sont possibles pour une demande. Leur total, sans ceux annulés, ne dépasse jamais le montant accepté.
- Pour corriger une erreur, l'entreprise annule le versement et en déclare un nouveau.
- La date du versement est comprise entre l'acceptation et aujourd'hui.
- **Argent jamais versé** : l'entreprise passe la demande acceptée à `UNPAID`, seulement si aucun versement n'est en cours. Le montant revient au projet, et elle ne voit plus les coordonnées de l'investisseur. C'est définitif, mais l'investisseur peut envoyer une nouvelle demande.
- Les versements continuent si le projet est retiré ou si l'entreprise n'est plus vérifiée.

## Raisons

- Les paiements mobiles sont souvent plafonnés : un prêt peut arriver en plusieurs fois.
- Une promesse non tenue ne doit pas bloquer un projet.

## Conséquences

- L'interface doit toujours distinguer les montants confirmés et non confirmés (`disbursements.confirmed` et `disbursements.unconfirmed`).
- Un versement sans réponse reste `DECLARED` sans limite de temps. Aucun rappel n'est envoyé : il n'y a pas encore d'e-mails (BE-37).
- Un désaccord qui dure n'a pas d'arbitre dans la plateforme. À examiner avec les conditions d'utilisation (JU-03).
- Une demande peut rester financée en partie. BE-31 doit calculer les remboursements sur l'argent confirmé, pas sur le montant accepté.
