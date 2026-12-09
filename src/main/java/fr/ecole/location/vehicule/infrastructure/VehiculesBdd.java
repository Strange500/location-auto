package fr.ecole.location.vehicule.infrastructure;

import java.util.List;
import java.util.Optional;

import fr.ecole.location.vehicule.model.Vehicule;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Accès aux véhicules en base. Seule classe que la couche métier appelle :
 * elle ne voit jamais les entités JPA.
 */
@Component
@Transactional
public class VehiculesBdd {
    private final VehiculeRepository vehicules;
    private final VehiculeMapper mapper;

    public VehiculesBdd(VehiculeRepository vehicules, VehiculeMapper mapper) {
        this.vehicules = vehicules;
        this.mapper = mapper;
    }

    public List<Vehicule> lister() {
        return vehicules.findAllByOrderByMarqueAscModeleAscImmatriculationAsc().stream()
                .map(mapper::versMetier)
                .toList();
    }

    public Optional<Vehicule> trouver(Long id) {
        return vehicules.findById(id).map(mapper::versMetier);
    }

    /**
     * Lit le véhicule en posant un verrou d'écriture jusqu'à la fin de la transaction appelante.
     * À appeler depuis une méthode transactionnelle du service.
     */
    public Optional<Vehicule> verrouiller(Long id) {
        return vehicules.verrouiller(id).map(mapper::versMetier);
    }

    public boolean existeImmatriculation(String immatriculation) {
        return vehicules.existsByImmatriculation(immatriculation);
    }

    public Vehicule enregistrer(Vehicule vehicule) {
        return mapper.versMetier(vehicules.save(mapper.versEntite(vehicule)));
    }
}
