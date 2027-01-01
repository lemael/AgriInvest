# ADR-0013 : Profil et vie privée des investisseurs

- Statut : accepté
- Date : 2027-01-01
- Tâches : BE-24 (profil), BE-25 (abonnements)

## Décision

- **Profil demandé au dernier moment** : un investisseur parcourt le catalogue et s'abonne sans profil. Le profil est obligatoire pour envoyer une demande d'investissement (BE-28).
- **Abonnés anonymes** : une entreprise voit son nombre d'abonnés, jamais leur identité. Elle découvre un investisseur quand il lui envoie une demande.
- **Entreprise qui n'est plus vérifiée** : elle disparaît de la liste des entreprises suivies, sans perdre ses abonnés. Elle y revient si elle est de nouveau vérifiée. L'investisseur peut toujours se désabonner.
- L'adresse e-mail est celle du compte : elle n'est pas saisie une deuxième fois.
- Un investisseur peut habiter dans n'importe quel pays.

## Raisons

- Demander moins de données personnelles limite les abandons et les obligations de protection des données (JU-02).

## Conséquences

- Les abonnements sont enregistrés avec l'identifiant du compte, car le profil peut ne pas exister.
- BE-28 refuse une demande sans profil. Il doit aussi décider si la demande garde une copie du profil, qui reste modifiable.
- BE-29 montre à l'entreprise le profil des seuls investisseurs qui lui ont envoyé une demande.
- Accepter des investisseurs de l'étranger peut avoir des conséquences légales, à vérifier avec le juriste (JU-01).
