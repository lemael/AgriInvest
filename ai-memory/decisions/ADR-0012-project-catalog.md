# ADR-0012 : Catalogue des projets et liste des régions

- Statut : accepté
- Date : 2027-01-01
- Tâche : BE-23

## Décision

- Le catalogue montre les projets publiés dont l'entreprise est vérifiée au moment de la lecture, avec les informations publiques de l'entreprise (ADR-0006). Un projet caché donne la même erreur 404 qu'un projet inexistant.
- Filtres : secteur, région, entreprise, montant minimum et maximum, durée maximale, mode de remboursement. Les plus récents d'abord.
- La région d'une entreprise est choisie dans la liste des dix régions du Cameroun, et non plus écrite librement.
- `project` ne lit pas la table `company` : il demande au module `company` les identifiants des entreprises vérifiées, puis leurs informations publiques (ADR-0002). Les deux lectures se font dans la même transaction `REPEATABLE_READ`.

## Conséquences

- Chaque recherche charge les identifiants de toutes les entreprises vérifiées du secteur et de la région. Suffisant pour quelques milliers d'entreprises ; au-delà, copier le secteur, la région et le statut dans `project` avec des événements.
- Ajouter un pays demandera une autre liste de régions.
