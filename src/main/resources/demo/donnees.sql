-- Le premier permis fictif sert de repère. PostgreSQL arbitre deux démarrages simultanés
-- sur son index unique. L'instruction entière est atomique.
WITH premier_client AS (
    INSERT INTO client (nom, prenom, date_naissance, numero_permis, adresse)
    VALUES ('Delmas', 'Nora', DATE '1989-04-12', 'DEMO-PERMIS-01', '1 avenue Fictive, Lyon')
    ON CONFLICT (numero_permis) DO NOTHING
    RETURNING id, numero_permis
),
autres_clients AS (
    INSERT INTO client (nom, prenom, date_naissance, numero_permis, adresse)
    SELECT exemple.*
    FROM premier_client
    CROSS JOIN (VALUES
        ('Rivière', 'Yanis', DATE '1995-09-03', 'DEMO-PERMIS-02', '2 avenue Fictive, Tours'),
        ('Mercier', 'Lina', DATE '1982-02-25', 'DEMO-PERMIS-03', '3 avenue Fictive, Rennes')
    ) AS exemple(nom, prenom, naissance, permis, adresse)
    RETURNING id, numero_permis
),
clients_demo AS (
    SELECT id, numero_permis FROM premier_client
    UNION ALL
    SELECT id, numero_permis FROM autres_clients
),
vehicules_demo AS (
    INSERT INTO vehicule (marque, modele, motorisation, couleur, immatriculation, date_acquisition, etat)
    SELECT exemple.*
    FROM premier_client
    CROSS JOIN (VALUES
        ('Renault', 'Clio', 'Hybride', 'Bleu', 'DEMO-001', DATE '2024-06-03', 'DISPONIBLE'),
        ('Peugeot', '208', 'Essence', 'Gris', 'DEMO-002', DATE '2024-09-21', 'EN_LOCATION'),
        ('Toyota', 'Yaris', 'Hybride', 'Rouge', 'DEMO-003', DATE '2023-08-14', 'EN_LOCATION'),
        ('Citroën', 'C3', 'Essence', 'Blanc', 'DEMO-004', DATE '2025-01-11', 'EN_PANNE')
    ) AS exemple(marque, modele, motorisation, couleur, plaque, acquisition, etat)
    RETURNING id, immatriculation
)
INSERT INTO contrat (client_id, vehicule_id, debut_prevu, fin_prevue, depart_reel,
                     retour_reel, annule_le, motif_annulation, statut)
SELECT c.id, v.id, now() + exemple.debut, now() + exemple.fin, now() + exemple.depart,
       now() + exemple.retour, now() + exemple.annulation, exemple.motif, exemple.statut
FROM (VALUES
    ('DEMO-PERMIS-01', 'DEMO-001', interval '-10 minutes', interval '2 hours',
     NULL, NULL, NULL, NULL, 'EN_ATTENTE'),
    ('DEMO-PERMIS-02', 'DEMO-002', interval '-1 hour', interval '5 minutes',
     interval '-1 hour', NULL, NULL, NULL, 'EN_COURS'),
    ('DEMO-PERMIS-03', 'DEMO-002', interval '10 minutes', interval '1 hour',
     NULL, NULL, NULL, NULL, 'EN_ATTENTE'),
    ('DEMO-PERMIS-03', 'DEMO-003', interval '-3 hours', interval '-30 minutes',
     interval '-3 hours', NULL, NULL, NULL, 'EN_RETARD'),
    ('DEMO-PERMIS-02', 'DEMO-001', interval '-2 days', interval '-1 day',
     interval '-2 days', interval '-25 hours', NULL, NULL, 'TERMINE'),
    ('DEMO-PERMIS-01', 'DEMO-004', interval '1 hour', interval '3 hours',
     NULL, NULL, interval '-10 minutes', 'PANNE', 'ANNULE')
) AS exemple(permis, plaque, debut, fin, depart, retour, annulation, motif, statut)
JOIN clients_demo c ON c.numero_permis = exemple.permis
JOIN vehicules_demo v ON v.immatriculation = exemple.plaque;
