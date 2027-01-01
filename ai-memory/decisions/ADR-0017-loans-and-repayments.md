# ADR-0017 : Prêts et remboursements

- Statut : accepté
- Date : 2027-01-01
- Tâche : BE-31

## Décision

### Début du prêt

- L'entreprise **clôture les versements** quand tout l'argent est arrivé. Chaque versement doit être confirmé ou annulé, et au moins un confirmé.
- Le prêt porte sur la somme confirmée, pas sur le montant accepté. La partie jamais versée revient au projet.
- Il commence le jour de la clôture, aux conditions du projet. La demande passe à `LENT`. C'est définitif.

### Échéancier

- Total à rembourser : somme prêtée plus les intérêts, arrondi au franc.
- `AT_END` : une seule échéance, à la fin de la durée.
- `MONTHLY` : mensualités égales arrondies au franc inférieur. La dernière absorbe l'arrondi.
- Chaque échéance tombe le même jour du mois que le début, ou le dernier jour si ce jour n'existe pas.

### Remboursements

- Mêmes règles que les versements ([ADR-0016](ADR-0016-disbursements.md)) : l'entreprise déclare, l'investisseur confirme ou conteste.
- Le montant est libre, même en avance. Le total, sans les remboursements annulés, ne dépasse jamais la somme à rembourser.
- L'argent confirmé paie les échéances les plus anciennes d'abord.
- **Retard** : une échéance est en retard le lendemain de sa date si l'argent **confirmé** ne la couvre pas. Aucune pénalité n'est calculée.
- Statut du prêt, calculé à chaque lecture : `ONGOING`, `LATE` ou `REPAID`.

## Conséquences

- Un remboursement anticipé ne réduit pas les intérêts.
- Si l'investisseur oublie de confirmer, le prêt peut paraître en retard. L'interface doit montrer `repayments.unconfirmed` à côté du retard. Un rappel dépend des e-mails (BE-37).
- Si l'entreprise ne clôture jamais les versements, le prêt ne commence pas et l'investisseur n'a pas d'échéancier. À traiter avec les rappels (BE-37) et les conditions d'utilisation (JU-03).
- Le remboursement anticipé, les retards et les pénalités doivent être précisés dans le contrat de prêt (JU-03).
