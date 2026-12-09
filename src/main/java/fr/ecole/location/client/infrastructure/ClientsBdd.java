package fr.ecole.location.client.infrastructure;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import fr.ecole.location.client.model.Client;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Accès aux clients en base. Seule classe que la couche métier appelle :
 * elle ne voit jamais les entités JPA.
 */
@Component
@Transactional
public class ClientsBdd {
    private final ClientRepository clients;
    private final ClientMapper mapper;

    public ClientsBdd(ClientRepository clients, ClientMapper mapper) {
        this.clients = clients;
        this.mapper = mapper;
    }

    public List<Client> lister() {
        return clients.findAllByOrderByNomAscPrenomAsc().stream().map(mapper::versMetier).toList();
    }

    public Optional<Client> trouver(Long id) {
        return clients.findById(id).map(mapper::versMetier);
    }

    public boolean existeIdentite(String nom, String prenom, LocalDate dateNaissance) {
        return clients.existsByNomIgnoreCaseAndPrenomIgnoreCaseAndDateNaissance(nom, prenom, dateNaissance);
    }

    public boolean existePermis(String numeroPermis) {
        return clients.existsByNumeroPermis(numeroPermis);
    }

    public Client enregistrer(Client client) {
        return mapper.versMetier(clients.save(mapper.versEntite(client)));
    }
}
