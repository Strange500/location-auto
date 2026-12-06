package fr.ecole.location.vehicule;

import java.util.List;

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
        vehicules.save(new Vehicule(formulaire));
    }
}
