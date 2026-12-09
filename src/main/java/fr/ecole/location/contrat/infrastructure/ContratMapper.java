package fr.ecole.location.contrat.infrastructure;

import fr.ecole.location.client.infrastructure.ClientEntity;
import fr.ecole.location.client.infrastructure.ClientMapper;
import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.vehicule.infrastructure.VehiculeEntity;
import fr.ecole.location.vehicule.infrastructure.VehiculeMapper;
import org.springframework.stereotype.Component;

/**
 * Conversion entre le modèle métier {@link Contrat} et l'entité {@link ContratEntity}.
 * Les relations sont chargées paresseusement : la conversion vers le métier doit
 * s'exécuter dans une transaction (c'est le cas dans {@link ContratsBdd}).
 */
@Component
public class ContratMapper {
    private final ClientMapper clients;
    private final VehiculeMapper vehicules;

    public ContratMapper(ClientMapper clients, VehiculeMapper vehicules) {
        this.clients = clients;
        this.vehicules = vehicules;
    }

    public Contrat versMetier(ContratEntity entite) {
        return Contrat.reconstituer(entite.getId(),
                clients.versMetier(entite.getClient()),
                vehicules.versMetier(entite.getVehicule()),
                entite.getDebutPrevu(), entite.getFinPrevue(),
                entite.getDepartReel(), entite.getRetourReel(), entite.getAnnuleLe(),
                entite.getMotifAnnulation(), entite.getStatut());
    }

    /**
     * @param client   référence de l'entité client (sans relire la ligne)
     * @param vehicule référence de l'entité véhicule (sans relire la ligne)
     */
    public ContratEntity versEntite(Contrat contrat, ClientEntity client, VehiculeEntity vehicule) {
        return new ContratEntity(contrat.getId(), client, vehicule,
                contrat.getDebutPrevu(), contrat.getFinPrevue(),
                contrat.getDepartReel(), contrat.getRetourReel(), contrat.getAnnuleLe(),
                contrat.getMotifAnnulation(), contrat.getStatut());
    }
}
