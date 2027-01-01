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

- BE-22 doit ajouter le besoin de financement et l'exiger pour publier. D'ici là, un projet peut être publié sans conditions : ne pas ouvrir la plateforme avant BE-22.
- BE-23 ne montre aux investisseurs que les projets `PUBLISHED` d'une entreprise `VERIFIED` au moment de la lecture, car une entreprise peut perdre sa vérification après la publication.
- BE-28 et BE-29 doivent décider ce que deviennent les demandes en cours quand un projet est retiré.
