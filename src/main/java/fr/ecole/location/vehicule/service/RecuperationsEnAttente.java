package fr.ecole.location.vehicule.service;

/**
 * Besoin du fonctionnel véhicule, exprimé ici et implémenté par le fonctionnel contrat
 * (inversion de dépendance) : le véhicule ne dépend pas des contrats, et le cycle
 * {@code vehicule} ↔ {@code contrat} disparaît.
 */
public interface RecuperationsEnAttente {
    /** Vrai si une location interrompue par une panne attend encore la récupération du véhicule. */
    boolean existePour(Long vehiculeId);
}
