package fr.ecole.location.contrat.model;

public enum StatutContrat {
    EN_ATTENTE("En attente"),
    EN_COURS("En cours"),
    EN_RETARD("En retard"),
    TERMINE("Terminé"),
    ANNULE("Annulé");

    private final String libelle;

    StatutContrat(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
