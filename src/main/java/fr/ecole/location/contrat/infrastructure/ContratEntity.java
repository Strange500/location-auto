package fr.ecole.location.contrat.infrastructure;

import java.time.Instant;

import fr.ecole.location.client.infrastructure.ClientEntity;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.contrat.model.StatutContrat;
import fr.ecole.location.vehicule.infrastructure.VehiculeEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Représentation de la table {@code contrat}. Ne sort jamais de la couche infrastructure. */
@Entity
@Table(name = "contrat")
public class ContratEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id")
    private ClientEntity client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicule_id")
    private VehiculeEntity vehicule;

    private Instant debutPrevu;
    private Instant finPrevue;
    private Instant departReel;
    private Instant retourReel;
    private Instant annuleLe;

    @Enumerated(EnumType.STRING)
    private MotifAnnulation motifAnnulation;

    @Enumerated(EnumType.STRING)
    private StatutContrat statut;

    protected ContratEntity() {
    }

    public ContratEntity(Long id, ClientEntity client, VehiculeEntity vehicule, Instant debutPrevu, Instant finPrevue,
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

    public Long getId() { return id; }
    public ClientEntity getClient() { return client; }
    public VehiculeEntity getVehicule() { return vehicule; }
    public Instant getDebutPrevu() { return debutPrevu; }
    public Instant getFinPrevue() { return finPrevue; }
    public Instant getDepartReel() { return departReel; }
    public Instant getRetourReel() { return retourReel; }
    public Instant getAnnuleLe() { return annuleLe; }
    public MotifAnnulation getMotifAnnulation() { return motifAnnulation; }
    public StatutContrat getStatut() { return statut; }
}
