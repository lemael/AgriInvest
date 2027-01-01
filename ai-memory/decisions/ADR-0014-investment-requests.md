# ADR-0014 : Demandes d'investissement

- Statut : accepté
- Date : 2027-01-01
- Tâche : BE-28

## Décision

- **Une seule demande en attente** par investisseur et par projet. Il peut l'annuler tant que l'entreprise n'a pas répondu, puis en envoyer une autre.
- **Aucune réservation** : les demandes en attente ne réduisent pas le montant recherché, et leur total peut le dépasser. Seules les demandes acceptées le réduisent.
- Le montant est compris entre le minimum par investisseur et le montant recherché.
- Seul un projet du catalogue reçoit des demandes. Le profil d'investisseur est obligatoire ([ADR-0013](ADR-0013-investor-privacy.md)).
- **Projet retiré ou entreprise qui n'est plus vérifiée** : la demande reste en attente, avec `available: false`. L'investisseur peut toujours l'annuler.
- Une demande annulée reste enregistrée.
- La demande ne copie ni les conditions du prêt, figées dans le projet publié, ni le profil de l'investisseur, pour que l'entreprise ait toujours ses coordonnées à jour.

## Raisons

- Des demandes sans suite ne doivent pas empêcher les autres investisseurs de participer.

## Conséquences

- BE-29 doit vérifier, au moment d'accepter, que le projet est encore disponible et que le montant ne dépasse pas le reste à financer, même avec deux acceptations simultanées.
- Dès que des demandes sont acceptées (BE-29), le montant maximum d'une demande devient le reste à financer. Si ce reste est inférieur au minimum, seule une demande du montant exact du reste est possible.
- BE-29 doit décider si l'acceptation garde une copie du profil, comme preuve de l'accord.
