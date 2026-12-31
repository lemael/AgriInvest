# AGENTS.md

Point d'entrée pour tout agent IA travaillant sur AgriInvest.

## Avant de coder

1. Lire [ai-memory/README.md](ai-memory/README.md), l'index de la mémoire du projet.
2. Lire l'architecture, l'avancement et les tâches.
3. Lire uniquement les fiches des domaines concernés : frontend, backend ou database.
4. Consulter ensuite le code source.

## Méthode : TDD

Le projet est développé en TDD (développement piloté par les tests). Pour chaque comportement :

1. **Rouge** : écrire un test et vérifier qu'il échoue pour la bonne raison.
2. **Vert** : écrire le minimum de code pour le faire passer.
3. **Refactorisation** : améliorer le code en gardant tous les tests au vert.

- Ne pas écrire de code de production sans un test qui échoue d'abord.
- Pour corriger un bug, commencer par un test qui le reproduit.
- Ne jamais supprimer, désactiver ou affaiblir un test pour le faire passer.
- Une tâche est terminée seulement si tous les tests passent.

## Branches Git

Chaque tâche complexe se fait dans sa propre branche. Ne jamais pousser son travail directement sur la branche mère (`main`).

- **Tâche complexe** : elle ajoute ou modifie un comportement, touche plusieurs fichiers de code, le schéma de la base ou le déploiement. En cas de doute, créer une branche.
- **Tâche simple** : faute de frappe ou petite correction de documentation. La branche n'est pas obligatoire.

1. Partir de `main` à jour.
2. Créer une branche nommée `type/identifiant-description`, par exemple `feature/BE-14-animal-batch`. Types : `feature`, `fix`, `refactor`, `chore`.
3. Ne traiter qu'une seule tâche par branche.
4. Fusionner dans `main` seulement si tous les tests passent, que `ai-memory/` est à jour et que le responsable du projet a donné son accord.
5. Supprimer la branche après la fusion.

## Après chaque modification

Mettre à jour `ai-memory/` avant de considérer la tâche comme terminée, en suivant le tableau « Mise à jour » de l'index.

## Règles

- Si la mémoire et le code se contredisent, le code fait foi : corriger la mémoire.
- Un fichier de mémoire vide signifie « non documenté » : ne pas inventer son contenu.
- Ne jamais écrire de secret (mot de passe, clé d'API, jeton) dans `ai-memory/`.
