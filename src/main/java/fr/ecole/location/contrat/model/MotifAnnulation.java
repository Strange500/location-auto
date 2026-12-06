package fr.ecole.location.contrat.model;

public enum MotifAnnulation {
    PANNE("Panne du véhicule"),
    RETARD_PRECEDENT("Retard de la location précédente");

    private final String libelle;

    MotifAnnulation(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
