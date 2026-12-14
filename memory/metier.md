# Règles et décisions métier

## Référentiel du TP

- Un client porte un nom, un prénom, une date de naissance, un permis et une adresse. Le trio nom–prénom–date de naissance et le permis sont uniques. Le projet compare les noms sans tenir compte de la casse et stocke les permis en majuscules.
- Un véhicule porte une marque, un modèle, une motorisation, une couleur, une immatriculation, une date d’acquisition et un état. L’immatriculation est unique et stockée en majuscules. Les états sont `DISPONIBLE`, `EN_LOCATION` et `EN_PANNE`.
- Un contrat identifié relie un client à un véhicule avec un horaire de début et de fin. Un client peut louer plusieurs véhicules simultanément. Un véhicule accepte un seul contrat de location à la fois et une panne bloque les réservations de ce véhicule.

## Décisions de l’équipe

- **Unicité** — Les décorateurs de service vérifient les doublons sur les valeurs normalisées par le modèle métier et renvoient un message précis (409). Les contraintes SQL restent le filet de sécurité en cas de créations simultanées.
- **Créneau et départ** — Les réservations ont une date et une heure. La borne de fin est exclue, ce qui permet des créneaux contigus. La remise des clés fait passer le contrat de `EN_ATTENTE` à `EN_COURS` pendant son créneau, si le véhicule est disponible. L’heure de remise est conservée séparément de l’heure prévue.
- **Retour et retard** — Une location active non rendue à l’échéance passe à `EN_RETARD` et le véhicule reste `EN_LOCATION`. Si le véhicule manque encore au départ prévu d’une réservation suivante, celle-ci est annulée avec le motif `RETARD_PRECEDENT`. Un retour tardif effectué avant ce départ laisse la réservation suivante intacte. Le retour effectif clôt le contrat actif en `TERMINE` et traite aussi les départs bloqués entre deux exécutions de la tâche.
- **Panne** — Le sujet impose d’annuler les contrats en attente. L’équipe a aussi décidé d’interrompre la location active, y compris si elle est en retard. Le véhicule passe à `EN_PANNE` et son événement est enregistré ensemble en base. Le traitement différé annule les contrats avec le motif `PANNE` à l’heure de la déclaration. La remise en service attend ce traitement. L’heure d’arrêt et la récupération physique sont enregistrées séparément.
- **Remise en service** — Un agent la confirme. Pour une location interrompue, la récupération doit avoir été enregistrée. Les contrats annulés restent dans l’historique.
- **Transitions** — L’objet `Contrat` refuse les transitions absentes du diagramme d’états (409). Signaler le retard d’un contrat déjà en retard est sans effet, car la vérification des échéances et le retour tardif le rappellent.

Les horaires contractuels sont stockés sous forme d’instants. L’API reçoit des dates avec décalage horaire et renvoie les dates dans le fuseau d’agence configurable. [Service des contrats](../src/main/java/fr/ecole/location/contrat/service/ContratService.java) · [Modèle Contrat](../src/main/java/fr/ecole/location/contrat/model/Contrat.java) · [Couverture du TP dans le README](../README.md#couverture-du-sujet-du-tp)
