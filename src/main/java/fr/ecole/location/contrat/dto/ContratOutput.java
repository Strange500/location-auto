package fr.ecole.location.contrat.dto;

import java.time.OffsetDateTime;

import fr.ecole.location.client.model.Client;
import fr.ecole.location.commun.HorairesAgence;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.contrat.model.StatutContrat;
import fr.ecole.location.vehicule.model.EtatVehicule;
import fr.ecole.location.vehicule.model.Vehicule;
import io.swagger.v3.oas.annotations.media.Schema;

/** Contrat renvoyé par l'API. Les dates sont exprimées dans le fuseau de l'agence. */
@Schema(requiredProperties = {"id", "client", "vehicule", "debutPrevu", "finPrevue", "statut"})
public record ContratOutput(
        Long id,
        ClientResume client,
        VehiculeResume vehicule,
        OffsetDateTime debutPrevu,
        OffsetDateTime finPrevue,
        @Schema(nullable = true) OffsetDateTime departReel,
        @Schema(nullable = true) OffsetDateTime retourReel,
        @Schema(nullable = true) OffsetDateTime annuleLe,
        @Schema(nullable = true) MotifAnnulation motifAnnulation,
        StatutContrat statut) {

    public static ContratOutput depuis(Contrat contrat, HorairesAgence horaires) {
        return new ContratOutput(contrat.getId(),
                ClientResume.depuis(contrat.getClient()),
                VehiculeResume.depuis(contrat.getVehicule()),
                horaires.versAgence(contrat.getDebutPrevu()),
                horaires.versAgence(contrat.getFinPrevue()),
                horaires.versAgence(contrat.getDepartReel()),
                horaires.versAgence(contrat.getRetourReel()),
                horaires.versAgence(contrat.getAnnuleLe()),
                contrat.getMotifAnnulation(),
                contrat.getStatut());
    }

    @Schema(requiredProperties = {"id", "nomComplet"})
    public record ClientResume(Long id, String nomComplet) {
        static ClientResume depuis(Client client) {
            return new ClientResume(client.getId(), client.getNomComplet());
        }
    }

    @Schema(requiredProperties = {"id", "designation", "immatriculation", "etat"})
    public record VehiculeResume(Long id, String designation, String immatriculation, EtatVehicule etat) {
        static VehiculeResume depuis(Vehicule vehicule) {
            return new VehiculeResume(vehicule.getId(), vehicule.getDesignation(), vehicule.getImmatriculation(),
                    vehicule.getEtat());
        }
    }
}
