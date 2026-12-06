package fr.ecole.location.vehicule.service;

import java.util.List;

import fr.ecole.location.vehicule.dto.NouveauVehicule;
import fr.ecole.location.vehicule.model.Vehicule;
import fr.ecole.location.vehicule.repository.VehiculeRepository;
import org.springframework.stereotype.Service;

@Service
public class VehiculeService {
    private final VehiculeRepository vehicules;

    public VehiculeService(VehiculeRepository vehicules) {
        this.vehicules = vehicules;
    }

    public List<Vehicule> lister() {
        return vehicules.findAllByOrderByMarqueAscModeleAscImmatriculationAsc();
    }

    public void creer(NouveauVehicule formulaire) {
        vehicules.save(new Vehicule(formulaire.marque(), formulaire.modele(), formulaire.motorisation(),
                formulaire.couleur(), formulaire.immatriculation(), formulaire.dateAcquisition()));
    }
}
