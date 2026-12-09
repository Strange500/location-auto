package fr.ecole.location.client.service;

import java.util.List;

import fr.ecole.location.client.infrastructure.ClientsBdd;
import fr.ecole.location.client.model.Client;
import fr.ecole.location.commun.exception.IntrouvableException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implémentation de base, sans validation. Injectée uniquement dans le décorateur. */
@Service(ClientServiceImpl.NOM)
public class ClientServiceImpl implements ClientService {
    public static final String NOM = "clientServiceImpl";

    private final ClientsBdd clients;

    public ClientServiceImpl(ClientsBdd clients) {
        this.clients = clients;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Client> lister() {
        return clients.lister();
    }

    @Override
    @Transactional(readOnly = true)
    public Client trouver(Long id) {
        return clients.trouver(id).orElseThrow(() -> new IntrouvableException("Client introuvable."));
    }

    @Override
    @Transactional
    public Client creer(Client nouveau) {
        return clients.enregistrer(nouveau);
    }
}
