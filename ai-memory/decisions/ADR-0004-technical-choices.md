# ADR-0004 : Choix techniques de la première version

- Statut : accepté
- Date : 2026-12-31
- Décisions couvertes : D-05 à D-10

## Décision

| Décision | Choix | Raison |
|---|---|---|
| D-05 Modules | Ajout de `feed`, `investor` et `shared` ; résultats financiers dans `company` | Chaque responsabilité a une place claire |
| D-06 Authentification | Session avec cookie sécurisé | Plus simple et plus sûr qu'un jeton stocké dans le navigateur |
| D-07 Backend | Maven, REST + OpenAPI, Spring Data JPA, Flyway, Spring Security, Jakarta Validation, Spring Modulith, JUnit, Testcontainers | Outils courants de l'écosystème Spring, adaptés au TDD |
| D-08 Frontend | Vite, npm, Vue Router, Pinia, Tailwind CSS, Vitest, Playwright | Outils courants de l'écosystème Vue, adaptés au TDD |
| D-09 Application investisseurs | PWA | Installable sur mobile sans développer d'application native |
| D-10 Espace des entreprises | Même application Vue, pages réservées par rôle | Un seul frontend à développer et à déployer |

## Conséquences

- L'authentification par cookie impose une protection CSRF. Le frontend et l'API doivent être servis sous le même site.
- Une PWA dépend des possibilités du navigateur, notamment sur iPhone.
- Le code de l'espace entreprise est chargé séparément, pour ne pas alourdir l'application des investisseurs.
- Les versions exactes sont fixées à l'initialisation des projets.
