package fr.ecole.location.contrat.model;

import java.util.Set;

@io.swagger.v3.oas.annotations.media.Schema(enumAsRef = true)
public enum StatutContrat {
    EN_ATTENTE("En attente"),
    EN_COURS("En cours"),
    EN_RETARD("En retard"),
    TERMINE("Terminé"),
    ANNULE("Annulé");

    /** Location en cours : le véhicule est chez le client. */
    public static final Set<StatutContrat> ACTIFS = Set.of(EN_COURS, EN_RETARD);

    /** Statuts qui occupent un créneau du planning du véhicule. */
    public static final Set<StatutContrat> OCCUPENT_UN_CRENEAU = Set.of(EN_ATTENTE, EN_COURS, EN_RETARD);

    private final String libelle;

    StatutContrat(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
