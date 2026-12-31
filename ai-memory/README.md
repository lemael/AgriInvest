# Mémoire IA d'AgriInvest

Index de la mémoire partagée entre les agents IA. Point d'entrée : [AGENTS.md](../AGENTS.md).

## Ordre de lecture

### 1. Toujours

| Fichier | Contenu |
|---|---|
| [architecture/skill.md](architecture/skill.md) | Vue d'ensemble, composants et leurs relations |
| [progress/skill.md](progress/skill.md) | État actuel du projet |
| [tasks/skill.md](tasks/skill.md) | Tâches à faire, en cours et bloquées |

### 2. Selon la tâche

| Fichier | Contenu |
|---|---|
| [frontend/skill.md](frontend/skill.md) | Conventions et structure de `frontend/` |
| [backend/skill.md](backend/skill.md) | Conventions et structure de `backend/` |
| [database/skill.md](database/skill.md) | Schéma, relations et migrations |

### 3. Au besoin

| Emplacement | Contenu |
|---|---|
| [decisions/](decisions/) | Décisions d'architecture (ADR) et leurs raisons |
| [history/changelog.md](history/changelog.md) | Historique des changements |

## Mise à jour

| Ce qui a changé | Fichier à mettre à jour |
|---|---|
| Composant ou relation entre composants | `architecture/skill.md` |
| Structure ou convention d'un domaine | `skill.md` du domaine |
| Tâche commencée, terminée ou bloquée | `tasks/skill.md` |
| Fonctionnalité ou étape terminée | `progress/skill.md` |
| Choix technique important | Nouvel ADR : `decisions/ADR-NNNN-titre.md` |
| Toute modification notable | `history/changelog.md` |
