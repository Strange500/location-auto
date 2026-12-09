package fr.ecole.location.vehicule.infrastructure;

import fr.ecole.location.vehicule.model.Vehicule;
import org.springframework.stereotype.Component;

/** Conversion entre le modèle métier {@link Vehicule} et l'entité {@link VehiculeEntity}. */
@Component
public class VehiculeMapper {
    public Vehicule versMetier(VehiculeEntity entite) {
        return new Vehicule(entite.getId(), entite.getMarque(), entite.getModele(), entite.getMotorisation(),
                entite.getCouleur(), entite.getImmatriculation(), entite.getDateAcquisition(), entite.getEtat());
    }

    public VehiculeEntity versEntite(Vehicule vehicule) {
        return new VehiculeEntity(vehicule.getId(), vehicule.getMarque(), vehicule.getModele(),
                vehicule.getMotorisation(), vehicule.getCouleur(), vehicule.getImmatriculation(),
                vehicule.getDateAcquisition(), vehicule.getEtat());
    }
}
