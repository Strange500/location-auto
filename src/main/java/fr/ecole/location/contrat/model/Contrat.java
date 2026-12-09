package fr.ecole.location.contrat.model;

import java.time.Instant;

import fr.ecole.location.client.model.Client;
import fr.ecole.location.commun.exception.ConflitException;
import fr.ecole.location.vehicule.model.EtatVehicule;
import fr.ecole.location.vehicule.model.Vehicule;

import static fr.ecole.location.contrat.model.StatutContrat.ANNULE;
import static fr.ecole.location.contrat.model.StatutContrat.EN_ATTENTE;
import static fr.ecole.location.contrat.model.StatutContrat.EN_COURS;
import static fr.ecole.location.contrat.model.StatutContrat.EN_RETARD;
import static fr.ecole.location.contrat.model.StatutContrat.TERMINE;

/**
 * Contrat de location du point de vue métier : aucune dépendance à JPA.
 * Chaque transition vérifie l'état de départ et refuse les transitions impossibles
 * (machine à états du README). Le service garde l'orchestration et le verrou.
 */
public class Contrat {
    private final Long id;
    private final Client client;
    private final Vehicule vehicule;
    private final Instant debutPrevu;
    private final Instant finPrevue;
    private Instant departReel;
    private Instant retourReel;
    private Instant annuleLe;
    private MotifAnnulation motifAnnulation;
    private StatutContrat statut;

    /** Nouvelle réservation, en attente du départ. */
    public Contrat(Client client, Vehicule vehicule, Instant debut, Instant fin) {
        this(null, client, vehicule, debut, fin, null, null, null, null, EN_ATTENTE);
    }

    private Contrat(Long id, Client client, Vehicule vehicule, Instant debutPrevu, Instant finPrevue,
                    Instant departReel, Instant retourReel, Instant annuleLe,
                    MotifAnnulation motifAnnulation, StatutContrat statut) {
        this.id = id;
        this.client = client;
        this.vehicule = vehicule;
        this.debutPrevu = debutPrevu;
        this.finPrevue = finPrevue;
        this.departReel = departReel;
        this.retourReel = retourReel;
        this.annuleLe = annuleLe;
        this.motifAnnulation = motifAnnulation;
        this.statut = statut;
    }

    /** Recrée un contrat existant à partir de son état enregistré (utilisé par le mapper). */
    public static Contrat reconstituer(Long id, Client client, Vehicule vehicule, Instant debutPrevu, Instant finPrevue,
                                       Instant departReel, Instant retourReel, Instant annuleLe,
                                       MotifAnnulation motifAnnulation, StatutContrat statut) {
        return new Contrat(id, client, vehicule, debutPrevu, finPrevue, departReel, retourReel, annuleLe,
                motifAnnulation, statut);
    }

    public Long getId() { return id; }
    public Client getClient() { return client; }
    public Vehicule getVehicule() { return vehicule; }
    public Instant getDebutPrevu() { return debutPrevu; }
    public Instant getFinPrevue() { return finPrevue; }
    public Instant getDepartReel() { return departReel; }
    public Instant getRetourReel() { return retourReel; }
    public Instant getAnnuleLe() { return annuleLe; }
    public MotifAnnulation getMotifAnnulation() { return motifAnnulation; }
    public StatutContrat getStatut() { return statut; }

    /** Créneau ouvert (borne de fin exclue), contrat en attente et véhicule disponible. */
    public boolean peutDemarrer(Instant maintenant) {
        return statut == EN_ATTENTE
                && vehicule.getEtat() == EtatVehicule.DISPONIBLE
                && !maintenant.isBefore(debutPrevu)
                && maintenant.isBefore(finPrevue);
    }

    public boolean estActif() {
        return StatutContrat.ACTIFS.contains(statut);
    }

    /** Location interrompue par une panne dont le véhicule n'est pas encore revenu à l'agence. */
    public boolean attendRecuperation() {
        return statut == ANNULE
                && motifAnnulation == MotifAnnulation.PANNE
                && departReel != null
                && retourReel == null;
    }

    /** Remise des clés : EN_ATTENTE → EN_COURS. */
    public void demarrer(Instant maintenant) {
        if (statut != EN_ATTENTE) {
            throw new ConflitException("Seul un contrat en attente peut démarrer.");
        }
        departReel = maintenant;
        statut = EN_COURS;
    }

    /**
     * Échéance dépassée : EN_COURS → EN_RETARD.
     * Sans effet sur un contrat déjà en retard : la vérification des échéances et le retour
     * tardif rappellent cette méthode sur un contrat qui a déjà basculé.
     */
    public void signalerRetard() {
        if (statut == EN_RETARD) {
            return;
        }
        if (statut != EN_COURS) {
            throw new ConflitException("Seule une location en cours peut passer en retard.");
        }
        statut = EN_RETARD;
    }

    /** Retour du véhicule : EN_COURS ou EN_RETARD → TERMINE. */
    public void terminer(Instant maintenant) {
        if (!estActif()) {
            throw new ConflitException("Seule une location active peut être clôturée par un retour.");
        }
        retourReel = maintenant;
        statut = TERMINE;
    }

    /** Annulation d'un contrat en attente ou d'une location active (panne). */
    public void annuler(MotifAnnulation motif, Instant moment) {
        if (statut == TERMINE || statut == ANNULE) {
            throw new ConflitException("Un contrat terminé ou déjà annulé ne peut pas être annulé.");
        }
        motifAnnulation = motif;
        annuleLe = moment;
        statut = ANNULE;
    }

    /** Retour à l'agence d'un véhicule tombé en panne pendant la location. */
    public void enregistrerRecuperation(Instant maintenant) {
        if (!attendRecuperation()) {
            throw new ConflitException("Ce contrat n’attend pas de récupération après une panne.");
        }
        retourReel = maintenant;
    }
}
