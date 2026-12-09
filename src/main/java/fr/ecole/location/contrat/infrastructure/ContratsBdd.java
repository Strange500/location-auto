package fr.ecole.location.contrat.infrastructure;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import fr.ecole.location.client.infrastructure.ClientRepository;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.contrat.model.StatutContrat;
import fr.ecole.location.vehicule.infrastructure.VehiculeRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Accès aux contrats en base. Seule classe que la couche métier appelle :
 * elle ne voit jamais les entités JPA.
 * <p>
 * Depuis la séparation métier / entités, rien n'est enregistré automatiquement :
 * le service appelle {@link #enregistrer(Contrat)} après chaque transition.
 */
@Component
@Transactional
public class ContratsBdd {
    private final ContratRepository contrats;
    private final ClientRepository clients;
    private final VehiculeRepository vehicules;
    private final ContratMapper mapper;

    public ContratsBdd(ContratRepository contrats, ClientRepository clients, VehiculeRepository vehicules,
                       ContratMapper mapper) {
        this.contrats = contrats;
        this.clients = clients;
        this.vehicules = vehicules;
        this.mapper = mapper;
    }

    public List<Contrat> lister() {
        return contrats.findAllByOrderByDebutPrevuDescIdDesc().stream().map(mapper::versMetier).toList();
    }

    public Optional<Contrat> trouver(Long id) {
        return contrats.findById(id).map(mapper::versMetier);
    }

    public Optional<Long> trouverVehiculeId(Long contratId) {
        return contrats.trouverVehiculeId(contratId);
    }

    /** Véhicules dont une échéance est dépassée, à traiter par la tâche planifiée. */
    public List<Long> trouverVehiculesAvecEcheance(Instant maintenant) {
        return contrats.trouverVehiculesAvecEcheance(maintenant);
    }

    /** Vrai si un contrat qui occupe le planning chevauche [debut, fin[ (borne de fin exclue). */
    public boolean existeChevauchement(Long vehiculeId, Instant debut, Instant fin) {
        return contrats.existsByVehiculeIdAndStatutInAndDebutPrevuLessThanAndFinPrevueGreaterThan(
                vehiculeId, StatutContrat.OCCUPENT_UN_CRENEAU, fin, debut);
    }

    /** Location en cours ou en retard du véhicule (au plus une, garantie par un index unique partiel). */
    public Optional<Contrat> trouverActif(Long vehiculeId) {
        return contrats.findByVehiculeIdAndStatutIn(vehiculeId, StatutContrat.ACTIFS).map(mapper::versMetier);
    }

    public List<Contrat> trouverEnAttente(Long vehiculeId) {
        return contrats.findByVehiculeIdAndStatut(vehiculeId, StatutContrat.EN_ATTENTE).stream()
                .map(mapper::versMetier)
                .toList();
    }

    /** Réservations en attente dont le départ prévu est compris entre {@code debut} et {@code fin} inclus. */
    public List<Contrat> trouverEnAttenteEntre(Long vehiculeId, Instant debut, Instant fin) {
        return contrats.findByVehiculeIdAndStatutAndDebutPrevuBetween(vehiculeId, StatutContrat.EN_ATTENTE, debut, fin)
                .stream()
                .map(mapper::versMetier)
                .toList();
    }

    public boolean existeRecuperationEnAttente(Long vehiculeId) {
        return contrats.existsByVehiculeIdAndStatutAndMotifAnnulationAndDepartReelIsNotNullAndRetourReelIsNull(
                vehiculeId, StatutContrat.ANNULE, MotifAnnulation.PANNE);
    }

    public Contrat enregistrer(Contrat contrat) {
        ContratEntity entite = mapper.versEntite(contrat,
                clients.getReferenceById(contrat.getClient().getId()),
                vehicules.getReferenceById(contrat.getVehicule().getId()));
        return mapper.versMetier(contrats.save(entite));
    }
}
