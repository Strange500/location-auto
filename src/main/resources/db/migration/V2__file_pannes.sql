-- Une seule panne peut être en attente par véhicule. La remise en service
-- attend la consommation de cette ligne.
CREATE TABLE panne_a_traiter (
    vehicule_id bigint PRIMARY KEY REFERENCES vehicule(id),
    survenue_le timestamptz NOT NULL
);
