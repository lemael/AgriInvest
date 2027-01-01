# ADR-0010 : Publication des projets

- Statut : accepté
- Date : 2027-01-01
- Tâche : BE-21

## Décision

| Statut | Modifiable | Passage à ce statut |
|---|---|---|
| `DRAFT` | Oui | Création, même avant la vérification de l'entreprise |
| `PUBLISHED` | Non | Publication, seulement si l'entreprise est vérifiée |
| `WITHDRAWN` | Non | Retrait d'un projet publié, définitif |

- Un projet publié est entièrement figé : conditions de financement, titre et description. Pour le changer, l'entreprise le retire et en publie un nouveau.
- Une entreprise qui n'est plus vérifiée peut encore retirer ses projets.

## Raisons

- Un investisseur ne doit jamais voir un projet changer après sa demande.
- Un projet retiré reste enregistré, car des demandes ou des investissements peuvent y être liés.

## Conséquences

- Un projet ne peut être publié qu'avec son besoin de financement ([ADR-0011](ADR-0011-funding-need.md)).
- Le catalogue ([ADR-0012](ADR-0012-project-catalog.md)) ne montre aux investisseurs que les projets `PUBLISHED` d'une entreprise `VERIFIED` au moment de la lecture, car une entreprise peut perdre sa vérification après la publication.
- Les demandes en cours d'un projet retiré restent annulables, mais ne peuvent plus être acceptées ([ADR-0014](ADR-0014-investment-requests.md)).
