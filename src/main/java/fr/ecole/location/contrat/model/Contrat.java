package fr.ecole.location.contrat.model;

import java.time.Instant;

import fr.ecole.location.client.model.Client;
import fr.ecole.location.vehicule.model.EtatVehicule;
import fr.ecole.location.vehicule.model.Vehicule;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class Contrat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id")
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicule_id")
    private Vehicule vehicule;

    private Instant debutPrevu;
    private Instant finPrevue;
    private Instant departReel;
    private Instant retourReel;
    private Instant annuleLe;

    @Enumerated(EnumType.STRING)
    private MotifAnnulation motifAnnulation;

    @Enumerated(EnumType.STRING)
    private StatutContrat statut;

    protected Contrat() {
    }

    public Contrat(Client client, Vehicule vehicule, Instant debut, Instant fin) {
        this.client = client;
        this.vehicule = vehicule;
        debutPrevu = debut;
        finPrevue = fin;
        statut = StatutContrat.EN_ATTENTE;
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

    public boolean peutDemarrer(Instant maintenant) {
        return statut == StatutContrat.EN_ATTENTE
                && vehicule.getEtat() == EtatVehicule.DISPONIBLE
                && !maintenant.isBefore(debutPrevu)
                && maintenant.isBefore(finPrevue);
    }

    public boolean estActif() {
        return statut == StatutContrat.EN_COURS || statut == StatutContrat.EN_RETARD;
    }

    public boolean attendRecuperation() {
        return statut == StatutContrat.ANNULE
                && motifAnnulation == MotifAnnulation.PANNE
                && departReel != null
                && retourReel == null;
    }

    public void demarrer(Instant maintenant) {
        departReel = maintenant;
        statut = StatutContrat.EN_COURS;
    }

    public void signalerRetard() {
        statut = StatutContrat.EN_RETARD;
    }

    public void terminer(Instant maintenant) {
        retourReel = maintenant;
        statut = StatutContrat.TERMINE;
    }

    public void annuler(MotifAnnulation motif, Instant maintenant) {
        motifAnnulation = motif;
        annuleLe = maintenant;
        statut = StatutContrat.ANNULE;
    }

    public void enregistrerRecuperation(Instant maintenant) {
        retourReel = maintenant;
    }
}
