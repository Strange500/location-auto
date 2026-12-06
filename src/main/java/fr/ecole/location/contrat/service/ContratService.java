package fr.ecole.location.contrat.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import fr.ecole.location.client.model.Client;
import fr.ecole.location.client.repository.ClientRepository;
import fr.ecole.location.commun.RegleMetierException;
import fr.ecole.location.contrat.dto.NouvelleReservation;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.contrat.model.StatutContrat;
import fr.ecole.location.contrat.repository.ContratRepository;
import fr.ecole.location.vehicule.model.Vehicule;
import fr.ecole.location.vehicule.repository.VehiculeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static fr.ecole.location.contrat.model.StatutContrat.ANNULE;
import static fr.ecole.location.contrat.model.StatutContrat.EN_ATTENTE;
import static fr.ecole.location.contrat.model.StatutContrat.EN_COURS;
import static fr.ecole.location.contrat.model.StatutContrat.EN_RETARD;
import static fr.ecole.location.vehicule.model.EtatVehicule.DISPONIBLE;
import static fr.ecole.location.vehicule.model.EtatVehicule.EN_LOCATION;
import static fr.ecole.location.vehicule.model.EtatVehicule.EN_PANNE;
import static java.time.temporal.ChronoUnit.MINUTES;

@Service
public class ContratService {
    private static final Set<StatutContrat> ACTIFS = Set.of(EN_COURS, EN_RETARD);
    private static final Set<StatutContrat> CRENEAUX_OCCUPES = Set.of(EN_ATTENTE, EN_COURS, EN_RETARD);

    private final ContratRepository contrats;
    private final ClientRepository clients;
    private final VehiculeRepository vehicules;
    private final HorairesAgence horaires;

    public ContratService(ContratRepository contrats, ClientRepository clients,
                          VehiculeRepository vehicules, HorairesAgence horaires) {
        this.contrats = contrats;
        this.clients = clients;
        this.vehicules = vehicules;
        this.horaires = horaires;
    }

    @Transactional(readOnly = true)
    public List<Contrat> lister() {
        return contrats.findAllByOrderByDebutPrevuDescIdDesc();
    }

    @Transactional
    public Long reserver(NouvelleReservation reservation) {
        Instant debut = horaires.convertir(reservation.debut());
        Instant fin = horaires.convertir(reservation.fin());
        if (!fin.isAfter(debut)) {
            throw new RegleMetierException("La fin doit être postérieure au début.");
        }

        Vehicule vehicule = verrouiller(reservation.vehiculeId());
        Instant maintenant = horaires.maintenant();
        if (debut.isBefore(maintenant.truncatedTo(MINUTES)) || !fin.isAfter(maintenant)) {
            throw new RegleMetierException("Choisissez un créneau qui commence à partir de la minute actuelle.");
        }
        if (vehicule.getEtat() == EN_PANNE) {
            throw new RegleMetierException("Ce véhicule est en panne.");
        }
        if (vehicule.getEtat() == EN_LOCATION && debut.isBefore(maintenant)) {
            throw new RegleMetierException("Le véhicule est encore en location. Choisissez un départ futur.");
        }
        if (contrats.existsByVehiculeIdAndStatutInAndDebutPrevuLessThanAndFinPrevueGreaterThan(
                vehicule.getId(), CRENEAUX_OCCUPES, fin, debut)) {
            throw new RegleMetierException("Ce créneau chevauche déjà un contrat de ce véhicule.");
        }

        Client client = clients.findById(reservation.clientId())
                .orElseThrow(() -> new RegleMetierException("Client introuvable."));
        return contrats.save(new Contrat(client, vehicule, debut, fin)).getId();
    }

    @Transactional
    public void remettre(Long contratId) {
        Vehicule vehicule = verrouillerPourContrat(contratId);
        Contrat contrat = trouverContrat(contratId);
        Instant maintenant = horaires.maintenant();
        if (!contrat.peutDemarrer(maintenant)) {
            throw new RegleMetierException("Pour remettre les clés, le contrat doit être en attente, son créneau ouvert et le véhicule disponible.");
        }
        contrat.demarrer(maintenant);
        vehicule.changerEtat(EN_LOCATION);
    }

    @Transactional
    public void enregistrerRetour(Long contratId) {
        Vehicule vehicule = verrouillerPourContrat(contratId);
        Contrat contrat = trouverContrat(contratId);
        if (!contrat.estActif() || vehicule.getEtat() != EN_LOCATION) {
            throw new RegleMetierException("Seule une location active peut être clôturée par un retour.");
        }
        Instant maintenant = horaires.maintenant();
        traiterRetard(contrat, maintenant, true);
        contrat.terminer(maintenant);
        vehicule.changerEtat(DISPONIBLE);
    }

    @Transactional
    public void declarerPanne(Long vehiculeId) {
        Vehicule vehicule = verrouiller(vehiculeId);
        if (vehicule.getEtat() == EN_PANNE) {
            throw new RegleMetierException("Ce véhicule est déjà en panne.");
        }
        Instant maintenant = horaires.maintenant();

        contrats.findByVehiculeIdAndStatutIn(vehiculeId, ACTIFS)
                .ifPresent(contrat -> contrat.annuler(MotifAnnulation.PANNE, maintenant));
        for (Contrat contrat : contrats.findByVehiculeIdAndStatut(vehiculeId, EN_ATTENTE)) {
            contrat.annuler(MotifAnnulation.PANNE, maintenant);
        }
        vehicule.changerEtat(EN_PANNE);
    }

    @Transactional
    public void enregistrerRecuperation(Long contratId) {
        Vehicule vehicule = verrouillerPourContrat(contratId);
        Contrat contrat = trouverContrat(contratId);
        if (vehicule.getEtat() != EN_PANNE || !contrat.attendRecuperation()) {
            throw new RegleMetierException("Ce contrat n’attend pas de récupération après une panne.");
        }
        contrat.enregistrerRecuperation(horaires.maintenant());
    }

    @Transactional
    public void remettreEnService(Long vehiculeId) {
        Vehicule vehicule = verrouiller(vehiculeId);
        if (vehicule.getEtat() != EN_PANNE) {
            throw new RegleMetierException("Seul un véhicule en panne peut être remis en service.");
        }
        if (contrats.existsByVehiculeIdAndStatutAndMotifAnnulationAndDepartReelIsNotNullAndRetourReelIsNull(
                vehiculeId, ANNULE, MotifAnnulation.PANNE)) {
            throw new RegleMetierException("Enregistrez d’abord la récupération du véhicule depuis le contrat interrompu.");
        }
        vehicule.changerEtat(DISPONIBLE);
    }

    @Transactional
    public void actualiserEcheances(Long vehiculeId) {
        Vehicule vehicule = verrouiller(vehiculeId);
        if (vehicule.getEtat() == EN_LOCATION) {
            Instant maintenant = horaires.maintenant();
            contrats.findByVehiculeIdAndStatutIn(vehiculeId, ACTIFS)
                    .ifPresent(contrat -> traiterRetard(contrat, maintenant, false));
        }
    }

    private void traiterRetard(Contrat actif, Instant maintenant, boolean retourMaintenant) {
        if (maintenant.isBefore(actif.getFinPrevue())
                || (retourMaintenant && maintenant.equals(actif.getFinPrevue()))) {
            return;
        }

        actif.signalerRetard();
        List<Contrat> reservationsEchues = contrats.findByVehiculeIdAndStatutAndDebutPrevuBetween(
                actif.getVehicule().getId(), EN_ATTENTE, actif.getFinPrevue(), maintenant);
        for (Contrat reservation : reservationsEchues) {
            Instant departPrevu = reservation.getDebutPrevu();
            if (!retourMaintenant || departPrevu.isBefore(maintenant)) {
                reservation.annuler(MotifAnnulation.RETARD_PRECEDENT, departPrevu);
            }
        }
    }

    private Vehicule verrouillerPourContrat(Long contratId) {
        Long vehiculeId = contrats.trouverVehiculeId(contratId)
                .orElseThrow(() -> new RegleMetierException("Contrat introuvable."));
        return verrouiller(vehiculeId);
    }

    private Vehicule verrouiller(Long vehiculeId) {
        return vehicules.verrouiller(vehiculeId)
                .orElseThrow(() -> new RegleMetierException("Véhicule introuvable."));
    }

    private Contrat trouverContrat(Long contratId) {
        return contrats.findById(contratId)
                .orElseThrow(() -> new RegleMetierException("Contrat introuvable."));
    }
}
