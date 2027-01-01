# ADR-0019 : Styles, composants et langue du frontend

- Statut : accepté
- Date : 2027-01-01
- Tâche : FE-03

## Décision

- **Composants faits avec Tailwind CSS**, sans bibliothèque toute faite.
- **Français seul** pour la première version. L'anglais sera ajouté après les premiers retours.
- Couleurs limitées à celles de `frontend/src/styles/main.css` : vert pour les actions, jaune maïs pour la mise en valeur, rouge pour les erreurs. La palette de Tailwind est retirée.
- Polices du téléphone, sans rien télécharger.
- Thème clair seulement.

## Raisons

- Une application légère, pour les connexions lentes.
- Un style libre, pour se rapprocher de TikTok dans le fil vidéo.
- Deux langues demanderaient d'écrire et de vérifier chaque texte deux fois, y compris les messages du backend.

## Conséquences

- Chaque composant doit gérer lui-même l'accessibilité : clavier, lecteur d'écran, contraste. Ses tests le vérifient.
- Ajouter l'anglais demandera aussi de traduire les messages du backend, ou de les choisir dans le frontend selon leur `code`.
