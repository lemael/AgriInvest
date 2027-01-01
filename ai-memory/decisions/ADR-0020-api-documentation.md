# ADR-0020 : Documentation de l'API

- Statut : accepté
- Date : 2027-01-01
- Tâche : BE-34

## Décision

- La documentation est **générée depuis le code** avec springdoc, au format OpenAPI 3.1.
- Elle est **visible seulement en développement**. Ailleurs, ses adresses répondent comme des adresses inconnues.
- Une copie, `backend/openapi.json`, est versionnée. Un test échoue si elle ne correspond plus au code.
- Les tests d'intégration comparent leurs échanges réels à ce fichier.
- Une réponse contient toujours tous ses champs. Ceux qui peuvent être vides portent `@Nullable`.

## Raisons

- Le frontend génère ses types depuis ce fichier, sans lancer le backend. Une erreur dans le fichier deviendrait une erreur dans l'application.
- Une documentation écrite à la main finit par ne plus correspondre à l'API.
- En production, elle donnerait la liste des routes, y compris celles de l'administrateur.

## Conséquences

- Tout changement de l'API apparaît dans la pull request, dans la différence de `openapi.json`.
- Un champ vide que les tests ne rencontrent jamais n'est pas détecté : ajouter `@Nullable` en écrivant le champ.
- Masquer la documentation ne protège pas les routes : chaque route garde son contrôle d'accès.
