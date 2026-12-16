# Développement et vérification

## Lancement local

Le projet requiert un JDK 21. Le wrapper `./mvnw` fournit Maven. PostgreSQL est disponible via Docker Compose. Les commandes et les variables de connexion se trouvent dans le [README](../README.md#démarrage-et-démonstration) et la [configuration de Spring Boot](../src/main/resources/application.yml). Définissez `DB_PASSWORD` dans l’environnement ou dans le fichier local `.env`, que Compose et Spring Boot lisent depuis la racine. `DB_PORT` règle le port publié par Compose et celui de l’URL JDBC par défaut.

Le profil `demo` ajoute trois clients, quatre véhicules et six contrats fictifs au premier chargement. Son SQL utilise le premier numéro de permis fictif comme repère et insère le jeu en une instruction atomique. Un redémarrage conserve les contrats modifiés. Les échéances sont calculées au moment du premier chargement. Pour rejouer un scénario avec de nouvelles dates, utilisez une base de développement dédiée. [Jeu de démonstration](../src/main/resources/demo/donnees.sql)

La [pile de production](../compose.prod.yml) utilise les noms complets des images Docker Hub pour fonctionner avec Podman sans registre par défaut. L’image officielle Nginx génère sa configuration depuis [le modèle](../deploy/nginx.conf) avec les serveurs DNS du conteneur. Le [Dockerfile](../Dockerfile) reconstruit le front avec le schéma versionné, puis compile le JAR avec Maven. Le [contexte de construction](../.dockerignore) exclut le JAR et le HTML précompilés. Le déploiement ne nécessite aucun outil de compilation local.

## Front

Le front publié ([static/index.html](../src/main/resources/static/index.html)) est un fichier unique généré depuis [front](../front). Après un changement d’API, démarrez le back et lancez `pnpm run api:exporter` depuis `front/` pour régénérer les types depuis Springdoc. Après une modification du front, lancez `pnpm install` puis `pnpm run publier` dans `front/` (Node 18+ et pnpm). Le script régénère le client TypeScript depuis Springdoc, vérifie les types, compile avec Parcel et copie le résultat. `pnpm dev` sert le front avec rechargement à chaud et redirige `/api` vers le port 3000.

## Vérification d’un changement

- `./mvnw clean verify` lance toute la suite, dont l’intégration sur PostgreSQL avec Testcontainers. Docker doit être disponible. Le rapport JaCoCo est écrit dans `target/site/jacoco/index.html`.
- La CI ([workflow](../.github/workflows/ci.yml)) lance `./mvnw verify` et `pnpm exec tsc -b` sur chaque push vers `main` et chaque pull request.
- `./mvnw test -Dtest='*,!**/*IntegrationTest'` lance les tests unitaires sans conteneur : modèle, services, décorateurs, écouteur de panne, mappers et contrôleurs (`@WebMvcTest`).
- La suite d’intégration vérifie l’API de bout en bout, les doublons, les créneaux contigus, les tentatives concurrentes de réserver un véhicule, les retards, les annulations, la panne par événement et la récupération après panne. Elle provoque un échec SQL pendant une annulation pour vérifier que le véhicule et ses contrats conservent leur état initial. Elle vérifie aussi que Spring injecte bien les décorateurs et que les routes de la spécification Springdoc sont exactement celles des contrôleurs.
- Les tests pilotent une `Clock` pour avancer jusqu’aux échéances. La tâche réelle est désactivée dans cette suite, qui exerce le service et la sélection des échéances de façon déterministe.
- Pour une vérification manuelle, le profil `demo` propose un départ immédiat, un véhicule déjà en retard et un couple de réservations à échéances rapprochées. En configuration standard, `LOCATION_INTERVALLE` vaut `10s` et règle le délai après chaque vérification.

[Suite d’intégration](../src/test/java/fr/ecole/location/LocationAutoIntegrationTest.java) · [Configuration des horaires](../src/main/java/fr/ecole/location/config/ConfigurationHoraires.java)

## Présentation sur GitHub Pages

Dans **Settings → Pages → Build and deployment**, sélectionner **GitHub Actions** comme source. Le [workflow de publication](../.github/workflows/slides.yml) publie uniquement [index-slides.html](../index-slides.html) sous le nom `index.html`. Il se lance à chaque push sur `main` qui modifie les slides ou le workflow, et à la demande depuis **Actions**.
