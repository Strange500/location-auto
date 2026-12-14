package fr.ecole.location.vehicule.model;

@io.swagger.v3.oas.annotations.media.Schema(enumAsRef = true)
public enum EtatVehicule {
    DISPONIBLE("Disponible"),
    EN_LOCATION("En location"),
    EN_PANNE("En panne");

    private final String libelle;

    EtatVehicule(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
