package fr.ecole.location.client.service;

import java.util.List;

import fr.ecole.location.client.dto.NouveauClient;
import fr.ecole.location.client.model.Client;
import fr.ecole.location.client.repository.ClientRepository;
import org.springframework.stereotype.Service;

@Service
public class ClientService {
    private final ClientRepository clients;

    public ClientService(ClientRepository clients) {
        this.clients = clients;
    }

    public List<Client> lister() {
        return clients.findAllByOrderByNomAscPrenomAsc();
    }

    public void creer(NouveauClient formulaire) {
        clients.save(new Client(formulaire.nom(), formulaire.prenom(), formulaire.dateNaissance(),
                formulaire.numeroPermis(), formulaire.adresse()));
    }
}
