# ADR-0015 : Réponse de l'entreprise à une demande

- Statut : accepté
- Date : 2027-01-01
- Tâche : BE-29

## Décision

- **Montant entier ou refus** : l'entreprise accepte toute la demande ou la refuse avec un motif, que l'investisseur peut lire. Il peut ensuite envoyer une nouvelle demande.
- **Coordonnées après l'accord** : l'entreprise voit le nom, le type, la ville et le pays de l'investisseur. Le téléphone et l'e-mail apparaissent seulement après l'acceptation, et restent visibles pendant le prêt.
- Une décision est définitive, sauf si l'argent n'est jamais versé ([ADR-0016](ADR-0016-disbursements.md)).
- **Reste à financer** : montant recherché moins les demandes acceptées. Une acceptation ne peut jamais le dépasser.
- **Projet entièrement financé** : il quitte la liste du catalogue, mais reste lisible par son adresse. Il ne reçoit plus de demande.
- **Projet retiré ou entreprise qui n'est plus vérifiée** : l'entreprise peut refuser les demandes, pas les accepter.
- Une demande annulée par l'investisseur n'apparaît plus chez l'entreprise.

## Fonctionnement

- Le total accepté est enregistré dans `project.funded_amount`. Le catalogue l'utilise sans dépendre du module `investment`.
- Pour accepter, `RequestDecisionService` bloque d'abord le projet avec `ProjectService.lock`, puis lit la demande. Le total et le statut changent dans la même transaction.

## Conséquences

- Les demandes trop grandes pour le reste à financer restent en attente : l'entreprise les refuse ou l'investisseur les annule.
- L'acceptation ne garde pas de copie du profil : l'entreprise voit toujours les coordonnées à jour. Le contrat de prêt est signé hors de la plateforme, et c'est lui qui prouve l'identité du prêteur. À confirmer avec le juriste (JU-01).
- Retirer un projet ne change pas les demandes déjà acceptées.
- Versements, et cas de l'argent jamais versé : [ADR-0016](ADR-0016-disbursements.md).
