# ADR-0001 : Fondation technique du projet

- Statut : accepté
- Date : 2026-12-31

## Contexte

AgriInvest démarre sans code existant et a besoin d'une stack de base.

## Décision

- Frontend : Vue 3 + TypeScript
- Backend : Spring Boot + Java 21
- Base de données : PostgreSQL

## Raisons

À compléter : les raisons du choix et les alternatives étudiées n'ont pas été documentées.

## Conséquences

- Deux applications distinctes, chacune avec son langage et son outillage.
- Un contrat d'API doit être défini entre le frontend et le backend.
