# ADR-0002 : Monolithe modulaire pour le backend

- Statut : accepté pour le monolithe ; modules validés, dépendances proposées
- Date : 2026-12-31

## Contexte

AgriInvest démarre sans code existant. Son domaine couvre plusieurs sujets liés : entreprises, élevage, projets, investissements et fil vidéo.

## Décision

Le backend est une seule application Spring Boot avec une seule base PostgreSQL, découpée en modules métier aux limites vérifiées automatiquement.

## Raisons

- Un seul projet à développer, tester et déployer.
- Des transactions simples entre les données d'une même base.
- Des limites claires, qui évitent un code où tout dépend de tout.

## Alternatives écartées

- **Microservices** : déploiement, réseau et cohérence des données trop coûteux au démarrage.
- **Monolithe organisé par couches techniques** : les domaines se mélangent quand le projet grandit.

## Conséquences

- Tous les modules sont déployés ensemble.
- Les limites entre modules demandent de la discipline et des tests.
- Un module pourra être extrait plus tard si un besoin réel apparaît, par exemple le traitement des vidéos.
