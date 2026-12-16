# Guide des agents pour Location Auto

Location Auto est un TP de gestion des locations automobiles. Le projet utilise Java 21, Spring Boot (API REST), PostgreSQL et un front React compilé en un seul fichier (`front/`).

## Points d’entrée

- [README](README.md) pour le périmètre, les schémas, l’API et le démarrage.
- [Index de la mémoire](memory/README.md) pour retrouver le contexte durable du projet.
- [Règles métier](memory/metier.md) avant de modifier les contrats, les dates ou les états des véhicules.
- [Architecture](memory/architecture.md) pour repérer les couches et les transactions.
- [Développement et vérification](memory/developpement.md) pour lancer et tester l’application.

## Conventions du projet

- Placez les classes dans la fonctionnalité concernée sous `fr.ecole.location`. Les packages `client`, `vehicule` et `contrat` utilisent les couches `web` (contrôleurs REST), `dto` (entrées et sorties de l’API), `service` (métier), `model` (modèle métier sans JPA) et `infrastructure` (entités, repositories, mappers, services d’accès BDD). `contrat` ajoute `listener` et `scheduling`.
- Le modèle métier ne dépend jamais de JPA ni de Spring. Les services métier appellent les services d’accès BDD, jamais les repositories. Après une transition, enregistrez explicitement les objets modifiés.
- Un fonctionnel ne dépend pas d’un fonctionnel qui dépend de lui : `contrat` peut dépendre de `vehicule` et de `client`, l’inverse passe par un événement ou une interface déclarée côté appelant (ex. `RecuperationsEnAttente`).
- Les transitions de location sont orchestrées par le service métier, sous verrou du véhicule et dans une transaction. L’objet `Contrat` refuse lui-même les transitions impossibles.
- Une règle de validation métier est une étape de chaîne de responsabilité (`EtapeValidation`, dans `*.service.validation`) : ajoutez-la à la chaîne avec `puis(...)` plutôt qu’un `if` de plus dans le service.
- Le modèle métier ne porte aucune annotation swagger : la documentation OpenAPI se règle dans les DTO, les contrôleurs et `ConfigurationOpenApi`.
- Les erreurs métier passent par `IntrouvableException` (404), `ConflitException` (409) ou `ValidationMetierException` (400). Les contrôleurs n’ont pas de try/catch.
- Modifiez les contrôleurs et DTO Java. Depuis `front/`, lancez `pnpm run api:exporter` contre le back démarré pour générer `front/src/api/schema.d.ts`.
- Les fins de ligne sont en LF (`.gitattributes`), sauf `mvnw.cmd`. Lancez `./mvnw verify` avant de pousser : la CI fait de même.
- Versionnez les évolutions du schéma avec une nouvelle migration Flyway. Vérifiez les comportements qui dépendent de PostgreSQL avec la suite Testcontainers.
- Mettez à jour le README si le parcours utilisateur, l’API, le démarrage ou un schéma change. Consignez les décisions confirmées et durables dans le fichier de mémoire concerné. Vérifiez les chemins cités et appuyez les descriptions du comportement actuel sur le code et les tests.

La mémoire reste dans Git. Gardez-y le contexte propre au dépôt et utilisez des valeurs fictives dans les exemples.
