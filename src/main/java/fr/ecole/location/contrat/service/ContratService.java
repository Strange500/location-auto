package fr.ecole.location.contrat.service;

import java.time.Instant;
import java.util.List;

import fr.ecole.location.client.infrastructure.ClientsBdd;
import fr.ecole.location.client.model.Client;
import fr.ecole.location.commun.HorairesAgence;
import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.commun.exception.IntrouvableException;
import fr.ecole.location.commun.exception.ValidationMetierException;
import fr.ecole.location.contrat.infrastructure.ContratsBdd;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.vehicule.infrastructure.VehiculesBdd;
import fr.ecole.location.vehicule.model.Vehicule;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static fr.ecole.location.vehicule.model.EtatVehicule.DISPONIBLE;
import static fr.ecole.location.vehicule.model.EtatVehicule.EN_LOCATION;
import static fr.ecole.location.vehicule.model.EtatVehicule.EN_PANNE;
import static java.time.temporal.ChronoUnit.MINUTES;

/**
 * Cycle de vie des contrats : réservation, départ, retour, retard, récupération après panne.
 * Toute opération qui touche la disponibilité d'un véhicule pose d'abord un verrou d'écriture
 * sur ce véhicule, puis vérifie les règles dans la même transaction.
 */
@Service
public class ContratService {
    private final ContratsBdd contrats;
    private final ClientsBdd clients;
    private final VehiculesBdd vehicules;
    private final HorairesAgence horaires;

    public ContratService(ContratsBdd contrats, ClientsBdd clients, VehiculesBdd vehicules, HorairesAgence horaires) {
        this.contrats = contrats;
        this.clients = clients;
        this.vehicules = vehicules;
        this.horaires = horaires;
    }

    @Transactional(readOnly = true)
    public List<Contrat> lister() {
        return contrats.lister();
    }

    @Transactional(readOnly = true)
    public Contrat trouver(Long id) {
        return trouverContrat(id);
    }

    @Transactional
    public Contrat reserver(Long clientId, Long vehiculeId, Instant debut, Instant fin) {
        if (!fin.isAfter(debut)) {
            throw new ValidationMetierException("La fin doit être postérieure au début.");
        }

        Vehicule vehicule = verrouiller(vehiculeId);
        Instant maintenant = horaires.maintenant();
        if (debut.isBefore(maintenant.truncatedTo(MINUTES)) || !fin.isAfter(maintenant)) {
            throw new ValidationMetierException("Choisissez un créneau qui commence à partir de la minute actuelle.");
        }
        if (vehicule.getEtat() == EN_PANNE) {
            throw new ConflitException("Ce véhicule est en panne.");
        }
        if (vehicule.getEtat() == EN_LOCATION && debut.isBefore(maintenant)) {
            throw new ConflitException("Le véhicule est encore en location. Choisissez un départ futur.");
        }
        if (contrats.existeChevauchement(vehiculeId, debut, fin)) {
            throw new ConflitException("Ce créneau chevauche déjà un contrat de ce véhicule.");
        }

        Client client = clients.trouver(clientId)
                .orElseThrow(() -> new IntrouvableException("Client introuvable."));
        return contrats.enregistrer(new Contrat(client, vehicule, debut, fin));
    }

    @Transactional
    public Contrat remettre(Long contratId) {
        Vehicule vehicule = verrouillerPourContrat(contratId);
        Contrat contrat = trouverContrat(contratId);
        Instant maintenant = horaires.maintenant();
        if (!contrat.peutDemarrer(maintenant)) {
            throw new ConflitException("Pour remettre les clés, le contrat doit être en attente, son créneau ouvert et le véhicule disponible.");
        }
        contrat.demarrer(maintenant);
        vehicule.changerEtat(EN_LOCATION);
        vehicules.enregistrer(vehicule);
        return contrats.enregistrer(contrat);
    }

    @Transactional
    public Contrat enregistrerRetour(Long contratId) {
        Vehicule vehicule = verrouillerPourContrat(contratId);
        Contrat contrat = trouverContrat(contratId);
        if (!contrat.estActif() || vehicule.getEtat() != EN_LOCATION) {
            throw new ConflitException("Seule une location active peut être clôturée par un retour.");
        }
        Instant maintenant = horaires.maintenant();
        traiterRetard(contrat, maintenant, true);
        contrat.terminer(maintenant);
        vehicule.changerEtat(DISPONIBLE);
        vehicules.enregistrer(vehicule);
        return contrats.enregistrer(contrat);
    }

    @Transactional
    public Contrat enregistrerRecuperation(Long contratId) {
        Vehicule vehicule = verrouillerPourContrat(contratId);
        Contrat contrat = trouverContrat(contratId);
        if (vehicule.getEtat() != EN_PANNE || !contrat.attendRecuperation()) {
            throw new ConflitException("Ce contrat n’attend pas de récupération après une panne.");
        }
        contrat.enregistrerRecuperation(horaires.maintenant());
        return contrats.enregistrer(contrat);
    }

    /** Appelée par la tâche planifiée pour chaque véhicule dont une échéance est dépassée. */
    @Transactional
    public void actualiserEcheances(Long vehiculeId) {
        Vehicule vehicule = verrouiller(vehiculeId);
        if (vehicule.getEtat() != EN_LOCATION) {
            return;
        }
        Instant maintenant = horaires.maintenant();
        contrats.trouverActif(vehiculeId).ifPresent(actif -> {
            if (traiterRetard(actif, maintenant, false)) {
                contrats.enregistrer(actif);
            }
        });
    }

    /**
     * Passe la location en retard si son échéance est dépassée, et annule les réservations
     * suivantes dont le départ est bloqué.
     *
     * @param retourMaintenant vrai lors d'un retour : une réservation qui part exactement maintenant est conservée
     * @return vrai si l'échéance est dépassée (le contrat actif doit être enregistré)
     */
    private boolean traiterRetard(Contrat actif, Instant maintenant, boolean retourMaintenant) {
        if (maintenant.isBefore(actif.getFinPrevue())
                || (retourMaintenant && maintenant.equals(actif.getFinPrevue()))) {
            return false;
        }

        actif.signalerRetard();
        List<Contrat> reservationsEchues = contrats.trouverEnAttenteEntre(
                actif.getVehicule().getId(), actif.getFinPrevue(), maintenant);
        for (Contrat reservation : reservationsEchues) {
            Instant departPrevu = reservation.getDebutPrevu();
            if (!retourMaintenant || departPrevu.isBefore(maintenant)) {
                reservation.annuler(MotifAnnulation.RETARD_PRECEDENT, departPrevu);
                contrats.enregistrer(reservation);
            }
        }
        return true;
    }

    private Vehicule verrouillerPourContrat(Long contratId) {
        Long vehiculeId = contrats.trouverVehiculeId(contratId)
                .orElseThrow(() -> new IntrouvableException("Contrat introuvable."));
        return verrouiller(vehiculeId);
    }

    private Vehicule verrouiller(Long vehiculeId) {
        return vehicules.verrouiller(vehiculeId)
                .orElseThrow(() -> new IntrouvableException("Véhicule introuvable."));
    }

    private Contrat trouverContrat(Long contratId) {
        return contrats.trouver(contratId)
                .orElseThrow(() -> new IntrouvableException("Contrat introuvable."));
    }
}
