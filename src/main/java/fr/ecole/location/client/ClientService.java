package fr.ecole.location.client;

import java.util.List;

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
        clients.save(new Client(formulaire));
    }
}
