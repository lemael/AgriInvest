# Base de données

- SGBD : PostgreSQL 18
- En local : copier `backend/.env.example` vers `backend/.env`, remplacer le mot de passe, puis lancer `docker compose up -d --wait`
- Port local : 5432, accessible depuis la machine seulement
- Le mot de passe n'est lu qu'à la création du volume : le changer dans `.env` ne modifie pas une base existante
- Accès : uniquement par le backend

## Schéma

| Table | Module | Contenu |
|---|---|---|
| `account` | `auth` | Compte : e-mail, hash du mot de passe, rôle, date de création |
| `company` | `company` | Profil d'entreprise, lié à un seul compte par `account_id` (unique), et sa vérification : statut, motif de refus, dernière décision, `version` |
| `animal_species` | `livestock` | Espèces communes, identifiées par un code (`CHICKEN`), avec leur type d'élevage |
| `animal_breed` | `livestock` | Races communes, identifiées par un code (`COBB_500`), chacune liée à une espèce |
| `livestock_farm` | `livestock` | Élevage d'une entreprise (`company_id`) |
| `livestock_farm_species`, `livestock_farm_breed` | `livestock` | Espèces et races d'un élevage |
| `animal_batch` | `livestock` | Lot d'animaux d'un élevage (`farm_id`) |
| `mortality_record` | `livestock` | Déclaration de mortalité d'un lot (`batch_id`), annulable mais jamais effacée |
| `production_record` | `livestock` | Œufs, lait ou pesée d'un lot (`batch_id`), annulable mais jamais effacé |
| `livestock_sale` | `livestock` | Vente d'un élevage (`farm_id`), liée à un lot seulement pour une vente d'animaux |
| `project` | `project` | Projet d'une entreprise (`company_id`) : titre, description, statut, conditions du prêt |
| `investor` | `investor` | Profil d'investisseur, lié à un seul compte par `account_id` (unique) |
| `project_expense` | `project` | Dépenses prévues avec les fonds d'un projet |

`flyway_schema_history` est gérée par Flyway.

## Conventions de nommage

- Code et base de données : anglais (`Company`, `AnimalBatch`).
- Colonnes : `snake_case` (`legal_form`).
- Interface utilisateur : français.
- Montants : `numeric` avec un code devise (`XAF` au lancement, sans décimales).
- Schéma modifié uniquement par des migrations Flyway.

## Migrations

- Emplacement : `backend/src/main/resources/db/migration/`. Flyway les applique au démarrage de l'application.
- Nom : `VAAAAMMJJHHMM__module_description.sql`, par exemple `V202612311555__shared_initialize_schema.sql`. La date et l'heure évitent que deux branches utilisent le même numéro. Un nom invalide bloque le démarrage.
- Ne jamais modifier une migration déjà fusionnée dans `main` : en créer une nouvelle.
- Avant la fusion, si `main` contient une migration plus récente, renommer la sienne avec une date postérieure.
- Une migration ne concerne qu'un seul module.

## Entités

Description métier. Sauf pour `Company`, `Investor`, `LivestockFarm`, `AnimalSpecies`, `AnimalBreed`, `AnimalBatch`, `MortalityRecord`, `ProductionRecord` et `LivestockSale`, déjà créées, les noms de champs et les types sont des propositions, à valider avant la migration qui crée la table.

### Entreprise (`Company`)

Entreprise agricole ou d'élevage qui présente ses activités et cherche des financements.

| Information | Champ | Type | Exemple |
|---|---|---|---|
| Identifiant | `id` | UUID | |
| Nom | `name` | texte | AgroPlus SARL |
| Forme juridique | `legal_form` | liste | `SOLE_PROPRIETORSHIP` (entreprise individuelle), `SARL`, `SA`, `SAS`, `COOPERATIVE`, `GIC` (groupe d'initiative commune), `OTHER` |
| Secteur d'activité | `sector` | liste | `AGRICULTURE`, `LIVESTOCK` |
| Sous-secteur | `sub_sector` | texte | Culture du maïs, élevage de poulets |
| Date de création | `founded_on` | date | 2022-03-15 |
| Numéro d'enregistrement | `registration_number` | texte | RCCM ou autre registre |
| Numéro fiscal | `tax_number` | texte | |
| Adresse | `city`, `region`, `country` | texte | |
| Téléphone | `phone` | texte | +237... |
| E-mail | `email` | texte | contact@agroplus.com |
| Site web | `website` | texte | https://www.agroplus.com |
| Responsable | `manager_name` | texte | Nom du directeur |
| Nombre d'employés | `employee_count` | entier | 15 |
| Superficie totale | `total_area_ha` | décimal | 20 hectares |

- Obligatoires : nom, forme juridique, secteur, ville et région. Le reste est facultatif.
- `country` est un code à deux lettres, fixé à `CM` par le backend.
- `region` est un code de la liste ci-dessous ; l'interface affiche le nom français.

| Code | Région | Code | Région |
|---|---|---|---|
| `ADAMAWA` | Adamaoua | `NORTH` | Nord |
| `CENTRE` | Centre | `NORTHWEST` | Nord-Ouest |
| `EAST` | Est | `WEST` | Ouest |
| `FAR_NORTH` | Extrême-Nord | `SOUTH` | Sud |
| `LITTORAL` | Littoral | `SOUTHWEST` | Sud-Ouest |

- Téléphone au format international sans espace. Site web commençant par `https://` ou `http://`.
- Statuts de vérification : `PENDING`, `VERIFIED`, `REJECTED`. Règles : [ADR-0007](../decisions/ADR-0007-company-verification.md).
- Informations visibles par les investisseurs : [ADR-0006](../decisions/ADR-0006-company-profile-visibility.md).

#### Données agricoles

Une entreprise peut avoir plusieurs éléments dans chaque catégorie : ce sont des données liées, pas des champs de l'entreprise.

| Catégorie | Informations |
|---|---|
| Terrains | Nombre de parcelles, superficie, localisation |
| Cultures | Maïs, cacao, manioc, riz, tomates |
| Production | Quantité produite en kg ou tonnes |
| Semences | Type, fournisseur, quantité |
| Engrais | Type, quantité, coût |
| Irrigation | Type de système, consommation d'eau |
| Récoltes | Date, quantité, qualité |
| Stockage | Quantité disponible, entrepôt |
| Vente | Prix de vente, clients, chiffre d'affaires |
| Machines | Tracteurs, équipements, maintenance |

#### Données d'élevage

Le modèle doit convenir à un petit élevage familial comme à une exploitation professionnelle, et gérer plusieurs espèces sans application différente pour chaque activité.

##### 1. Identification de l'exploitation

| Information | Exemple |
|---|---|
| Type d'élevage | Aviculture, bovin, porcin, caprin, ovin, pisciculture |
| Espèces élevées | Poulets, poules pondeuses, bovins, porcs |
| Races | Cobb 500, Ross 308, Holstein |
| Nombre de bâtiments | 4 |
| Superficie de l'exploitation | 2 hectares |
| Capacité totale | 5 000 animaux |
| Responsable de l'élevage | Nom du responsable |
| Mode d'élevage | Intensif, extensif, semi-intensif |
| Date de démarrage | 2024 |

Règles de `LivestockFarm` :

- Obligatoires : un nom, qui distingue les élevages d'une même entreprise, et au moins une espèce. Le reste est facultatif.
- Le type d'élevage n'est pas saisi : il est déduit des espèces (`farming_type`), pour éviter deux informations contradictoires.
- Chaque race choisie doit appartenir à une des espèces de l'élevage.
- Mode d'élevage : `INTENSIVE`, `SEMI_INTENSIVE`, `EXTENSIVE`.
- Un élevage peut être saisi avant la vérification de l'entreprise. Les investisseurs ne le voient pas (D-14).

##### 2. Gestion des animaux

| Information | Exemple |
|---|---|
| Espèce | Poulet |
| Race | Cobb 500 |
| Catégorie | Poulet de chair |
| Nombre initial | 1 000 |
| Nombre actuel | 950 |
| Sexe | Mâle, femelle, mixte |
| Date d'arrivée | 10/01/2027 |
| Âge | 3 semaines |
| Poids moyen | 1,2 kg |
| Origine | Fournisseur de poussins |
| Prix d'achat unitaire | 500 FCFA |
| Statut | En croissance, reproducteur, vendu, mort |

Les animaux sont regroupés en lots lorsque l'identification individuelle n'est pas nécessaire, par exemple 1 000 poussins achetés le même jour.

Règles de `AnimalBatch` :

- Obligatoires : nom (`LOT-001`), espèce, étape (`GROWING` ou `BREEDING`), nombre initial et date d'arrivée.
- Calculés, jamais saisis : nombre actuel, statut et âge actuel (âge à l'arrivée plus les jours écoulés). Règles : [ADR-0008](../decisions/ADR-0008-animal-count.md).
- L'espèce doit faire partie de celles de l'élevage, et ne peut plus en être retirée tant qu'un lot l'utilise.
- Prix d'achat unitaire en XAF, sans décimales.

##### 3. Alimentation

| Information | Exemple |
|---|---|
| Type d'aliment | Démarrage, croissance, finition |
| Fournisseur | Agro Feed |
| Quantité achetée | 500 kg |
| Prix d'achat | 250 000 FCFA |
| Quantité consommée | 350 kg |
| Consommation moyenne | 100 g / animal / jour |
| Date de distribution | 15/01/2027 |
| Stock restant | 150 kg |

##### 4. Santé et suivi vétérinaire

| Information | Exemple |
|---|---|
| Maladie | Newcastle |
| Symptômes | Difficultés respiratoires |
| Nombre d'animaux concernés | 30 |
| Date de détection | 20/01/2027 |
| Diagnostic | Diagnostic vétérinaire |
| Traitement | Traitement prescrit |
| Médicament | Produit vétérinaire |
| Quantité utilisée | 2 litres |
| Coût du traitement | 35 000 FCFA |
| Responsable | Vétérinaire |
| Résultat | Guérison, mortalité, suivi |

Suivre aussi les vaccinations, les traitements préventifs et les visites vétérinaires.

##### 5. Reproduction

Concerne principalement les élevages reproducteurs.

| Information | Exemple |
|---|---|
| Nombre de reproducteurs | 100 |
| Nombre de femelles | 80 |
| Nombre de mâles | 20 |
| Date de reproduction | 15/01/2027 |
| Type de reproduction | Naturelle, insémination artificielle |
| Nombre d'œufs pondus | 500 |
| Nombre d'œufs fécondés | 420 |
| Nombre d'œufs éclos | 380 |
| Nombre de naissances | 380 |
| Taux d'éclosion | 90,5 % (œufs éclos / œufs fécondés) |

##### 6. Production

| Type d'élevage | Informations à collecter |
|---|---|
| Poulets de chair | Nombre de poulets prêts, poids moyen, rendement |
| Poules pondeuses | Nombre d'œufs, taux de ponte, œufs cassés |
| Bovins laitiers | Litres de lait, quantité vendue, qualité |
| Bovins de viande | Poids moyen, croissance, animaux prêts à vendre |
| Porcs | Portées, porcelets, poids, croissance |
| Pisciculture | Quantité de poissons, poids moyen, mortalité, récolte |
| Caprins et ovins | Naissances, poids, croissance, animaux commercialisables |

Première version de `ProductionRecord` : œufs, lait et pesées. Règles : [ADR-0009](../decisions/ADR-0009-production-and-sales.md).

##### 7. Mortalité et pertes

| Information | Exemple |
|---|---|
| Lot concerné | LOT-001 |
| Date | 22/01/2027 |
| Nombre de morts | 15 |
| Cause présumée | Maladie |
| Cause confirmée | À déterminer |
| Nombre restant | 935 |
| Coût estimé des pertes | 7 500 FCFA |

Information particulièrement importante pour évaluer la performance réelle d'une exploitation.

Règles de `MortalityRecord` :

- Obligatoires : date, entre l'arrivée du lot et aujourd'hui, et nombre de morts, limité aux animaux restants.
- Calculé : coût estimé des pertes, égal au nombre de morts multiplié par le prix d'achat unitaire, s'il est connu.
- Le nombre restant est l'effectif actuel du lot ; il n'est pas enregistré dans chaque déclaration.

##### 8. Infrastructures et équipements

| Information | Exemple |
|---|---|
| Type d'infrastructure | Poulailler |
| Nombre | 4 |
| Capacité | 1 250 poulets |
| Surface | 200 m² |
| Système d'alimentation | Automatique |
| Système d'abreuvement | Automatique |
| Ventilation | Naturelle |
| Équipements | Mangeoires, abreuvoirs, incubateurs |
| Valeur estimée | 2 000 000 FCFA |
| État | Bon, moyen, mauvais |

##### 9. Commercialisation

| Information | Exemple |
|---|---|
| Produit vendu | Poulet de chair |
| Quantité disponible | 800 |
| Quantité vendue | 500 |
| Prix unitaire | 4 000 FCFA |
| Client | Marché / distributeur |
| Date de vente | 15/03/2027 |
| Chiffre d'affaires | 2 000 000 FCFA |
| Coût de production | À calculer |
| Marge estimée | À calculer |

Première version de `LivestockSale` : animaux, œufs et lait. Obligatoires : produit, date, quantité et prix unitaire. Le nom du client est facultatif et privé. Règles : [ADR-0009](../decisions/ADR-0009-production-and-sales.md).

##### Indicateurs de performance

À calculer automatiquement par AgriInvest.

| Indicateur | Utilité |
|---|---|
| Taux de mortalité | Mesurer les pertes animales |
| Taux de croissance | Suivre l'évolution du poids |
| Consommation alimentaire | Mesurer les besoins alimentaires |
| Indice de consommation | Évaluer l'efficacité alimentaire |
| Taux de reproduction | Évaluer la reproduction |
| Taux de ponte | Mesurer la productivité des pondeuses |
| Coût de production unitaire | Connaître le coût réel d'un animal ou d'un produit |
| Marge brute | Évaluer la rentabilité |
| Taux d'occupation | Mesurer l'utilisation des infrastructures |

##### Organisation des entités

Ne pas créer une seule table `Animal` contenant toutes les informations.

```text
Company
   |
   +---- LivestockFarm (0 à plusieurs)
               |
               +---- LivestockBuilding
               |
               +---- AnimalBatch
               |         |
               |         +---- Animal
               |         |
               |         +---- AnimalMovement
               |         |
               |         +---- MortalityRecord
               |
               +---- FeedingRecord
               |
               +---- VeterinaryRecord
               |
               +---- ReproductionRecord
               |
               +---- ProductionRecord
               |
               +---- LivestockSale
               |
               +---- Equipment

Listes communes à toute la plateforme :

AnimalSpecies
   |
   +---- AnimalBreed
```

- Une entreprise peut avoir plusieurs élevages ; un élevage appartient à une seule entreprise.
- `AnimalSpecies` et `AnimalBreed` sont partagées par tous les élevages. Chaque race est liée à une seule espèce.
- Contenu de départ : poulet, bovin, porc, chèvre, mouton et poisson ; races Cobb 500, Ross 308 et Holstein. Ajouter une espèce ou une race par une migration, sans jamais changer un code existant.
- Chaque `AnimalBatch` référence une espèce et, si elle est connue, une race.

`Animal` et `AnimalBatch` s'adaptent au type d'élevage : suivi individuel pour certains, par lots pour d'autres.

##### Première version

À créer d'abord : `LivestockFarm`, `AnimalBatch`, `MortalityRecord`, `ProductionRecord`, `LivestockSale`, `AnimalSpecies` et `AnimalBreed`.

Les autres entités d'élevage viendront ensuite.

##### Niveaux d'information

1. **Données opérationnelles** : animaux, alimentation, traitements, production et ventes.
2. **Données financières** : dépenses, revenus, coûts de production, bénéfices et dettes.
3. **Données d'investissement** : capacité de production, besoins de financement, utilisation des fonds et résultats des projets.

Un investisseur consulte les performances d'une exploitation sans accéder à toutes ses données opérationnelles.

### Investisseur (`Investor`)

Personne ou organisation qui découvre des entreprises et demande à investir dans leurs projets.

| Information | Champ | Type | Remarque |
|---|---|---|---|
| Identifiant | `id` | UUID | |
| Type | `type` | liste | `INDIVIDUAL` (particulier), `ORGANIZATION` (organisation) |
| Nom | `name` | texte | Nom de famille ou raison sociale |
| Prénom | `first_name` | texte | Obligatoire pour un particulier, interdit pour une organisation |
| Téléphone | `phone` | texte | Format international sans espace |
| Adresse | `city`, `country` | texte | Pays : code à deux lettres (ISO 3166-1), Cameroun ou étranger |

Tous ces champs sont obligatoires, sauf le prénom d'une organisation. L'e-mail et la date d'inscription sont ceux du compte. Règles : [ADR-0013](../decisions/ADR-0013-investor-privacy.md).

### Abonnement (`CompanySubscription`)

Table `company_subscription` : `account_id`, `company_id` et `created_at`, avec un seul abonnement par compte et par entreprise. Lié au compte, car le profil d'investisseur peut ne pas exister. Ne jamais montrer `account_id` à l'entreprise.

### Projet (`Project`)

Titre et description, obligatoires. Statuts : `DRAFT`, `PUBLISHED`, `WITHDRAWN`. Règles : [ADR-0010](../decisions/ADR-0010-project-publication.md).

Besoin de financement : montant recherché, montant minimum, taux d'intérêt total, durée, mode de remboursement et dépenses prévues. `funded_amount` est le total des demandes acceptées, sans celles jamais versées ([ADR-0015](../decisions/ADR-0015-request-decision.md)). Règles : [ADR-0011](../decisions/ADR-0011-funding-need.md).

### Demande d'investissement (`InvestmentRequest`)

Table `investment_request` : investisseur, projet, montant, devise et statut `PENDING`, `CANCELLED`, `ACCEPTED`, `LENT`, `REJECTED` ou `UNPAID`, avec la date de décision et le motif du refus. Un index unique partiel garantit une seule demande en attente par investisseur et par projet. Règles : [ADR-0014](../decisions/ADR-0014-investment-requests.md).

### Versement (`Disbursement`)

Table `disbursement` : demande, montant, devise, date de réception et statut `DECLARED`, `CONFIRMED`, `DISPUTED` ou `CANCELLED`, avec le motif de la contestation. Règles : [ADR-0016](../decisions/ADR-0016-disbursements.md).

### Prêt (`Loan`) et remboursement (`Repayment`)

Table `loan` : un seul prêt par demande, avec la somme prêtée, le total à rembourser, les conditions et la date de début. Les échéances et le statut sont calculés, jamais enregistrés.

Table `repayment` : mêmes colonnes que `disbursement`, avec `repaid_on`. Règles : [ADR-0017](../decisions/ADR-0017-loans-and-repayments.md).

### Relations

- Un investisseur peut s'abonner à plusieurs entreprises, et une entreprise peut avoir plusieurs abonnés.
- Une entreprise peut avoir plusieurs élevages.
- Une entreprise peut proposer plusieurs projets.
- Un investisseur peut envoyer plusieurs demandes d'investissement, chacune sur un projet.

Le portefeuille n'est pas une entité : il s'obtient à partir des abonnements, des investissements et des transactions.

## Concepts métier à modéliser

Déduits de la description du produit, à valider avant de créer des tables :

- Utilisateur (entreprise ou investisseur)
- Entreprise
- Annonce vidéo
- Résultat financier d'une entreprise
- Vérification d'une entreprise par un administrateur

## À décider

- Résultats financiers et indicateurs d'élevage visibles par les investisseurs (D-14)
- Données agricoles à suivre (reportées après la première version)
- Vérification de l'identité des investisseurs et des entreprises
- Modèle de données
- Durée de conservation des données personnelles
