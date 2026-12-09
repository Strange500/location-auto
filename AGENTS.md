# Guide des agents pour Location Auto

Location Auto est un TP de gestion des locations automobiles. Le projet utilise Java 21, Spring Boot, Thymeleaf et PostgreSQL.

## Points d’entrée

- [README](README.md) pour le périmètre, les schémas et le démarrage.
- [Index de la mémoire](memory/README.md) pour retrouver le contexte durable du projet.
- [Règles métier](memory/metier.md) avant de modifier les contrats, les dates ou les états des véhicules.
- [Architecture](memory/architecture.md) pour repérer les couches et les transactions.
- [Développement et vérification](memory/developpement.md) pour lancer et tester l’application.

## Conventions du projet

- Placez les classes dans la fonctionnalité concernée sous `fr.ecole.location`. Les packages `client`, `vehicule` et `contrat` utilisent les couches `web`, `dto`, `service`, `model` et `repository`.
- Appliquez les transitions de location dans le service métier. Pour les opérations sur un même véhicule, conservez la vérification sous verrou dans la transaction.
- Versionnez les évolutions du schéma avec une nouvelle migration Flyway. Vérifiez les comportements qui dépendent de PostgreSQL avec la suite Testcontainers.
- Mettez à jour le README si le parcours utilisateur, le démarrage ou un schéma change. Consignez les décisions confirmées et durables dans le fichier de mémoire concerné. Vérifiez les chemins cités et appuyez les descriptions du comportement actuel sur le code et les tests.

La mémoire reste dans Git. Gardez-y le contexte propre au dépôt et utilisez des valeurs fictives dans les exemples.
