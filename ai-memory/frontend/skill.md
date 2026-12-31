# Frontend

- Framework : Vue 3
- Langage : TypeScript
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

## À décider

- Outil de build et gestionnaire de paquets
- Routage et gestion d'état
- Bibliothèque de composants et styles
- Outils de test
