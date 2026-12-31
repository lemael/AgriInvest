# Frontend

- Framework : Vue 3
- Langage : TypeScript
- Build : Vite, avec npm
- Navigation : Vue Router
- État partagé : Pinia
- Styles : Tailwind CSS
- Tests : Vitest pour les composants, Playwright pour les parcours complets
- Format : PWA, conçue d'abord pour le mobile
- Code : `frontend/` (vide pour l'instant)

## Écrans de l'application investisseurs

### 1. Découverte (Home)

- Vidéos des entreprises (provenant de la rubrique "actualité de l'entreprise" du profil entreprise)
- Défilement vertical des vidéos (inspiré de TikTok)
- Bouton « S'abonner »
- Bouton « Investir »

### 2. Profil entreprise
liste d'onglets avec les informations suivantes :
- Présentation (texte "Description de l'entreprise" et photos (1-3) "des photo du gerant et de l'entreprise")
- Chiffres de vente (Tableaux)
- Historique financier (Tableaux et graphiques)
- Projets disponibles (Photos et vidéos)
- photos et vidéos de l'actualité de l'entreprise

### 3. Profil entreprise - rubrique (Investissements)

- Liste des besoins
- Montant recherché
- Utilisation des fonds
- Conditions de financement

### 4. Profil investisseur - Mon portefeuille

- Entreprises suivies
- Investissements réalisés
- Historique des transactions
- Remboursements et résultats

## Structure

| Dossier de `frontend/src/` | Contenu |
|---|---|
| `components/` | Composants réutilisables |
| `pages/` | Écrans de l'application |
| `services/` | Appels à l'API |
| `stores/` | État partagé |
| `types/` | Types TypeScript |

## Tests

Développement en TDD : le test est écrit avant le code. Règles complètes dans [AGENTS.md](../../AGENTS.md). Les parcours complets sont testés dans `tests/e2e/`, à la racine du projet.

## Espaces

Une seule application Vue, avec des pages réservées selon le rôle : investisseur, entreprise ou administrateur. Le backend contrôle toujours les droits : masquer une page ne suffit pas.

Choix techniques : [ADR-0004](../decisions/ADR-0004-technical-choices.md).

## À décider

- Bibliothèque de composants, ou composants faits avec Tailwind CSS
- Langues de l'interface : français seul ou français et anglais
