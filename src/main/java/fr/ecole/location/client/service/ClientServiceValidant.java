package fr.ecole.location.client.service;

import java.util.List;

import fr.ecole.location.client.infrastructure.ClientsBdd;
import fr.ecole.location.client.model.Client;
import fr.ecole.location.commun.exception.ConflitException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Décorateur : ajoute les règles d'unicité du sujet autour de {@link ClientServiceImpl}
 * sans le modifier (principe ouvert/fermé).
 * <ul>
 *   <li>{@code @Primary} : c'est lui que reçoivent les contrôleurs ;</li>
 *   <li>{@code @Qualifier} : il reçoit l'implémentation de base, et pas lui-même ;</li>
 *   <li>{@code @Transactional} sur {@code creer} : vérification et enregistrement dans la même transaction.</li>
 * </ul>
 * Les contraintes SQL restent le filet de sécurité en cas de créations simultanées.
 */
@Service
@Primary
public class ClientServiceValidant implements ClientService {
    private final ClientService delegue;
    private final ClientsBdd clients;

    public ClientServiceValidant(@Qualifier(ClientServiceImpl.NOM) ClientService delegue, ClientsBdd clients) {
        this.delegue = delegue;
        this.clients = clients;
    }

    @Override
    public List<Client> lister() {
        return delegue.lister();
    }

    @Override
    public Client trouver(Long id) {
        return delegue.trouver(id);
    }

    @Override
    @Transactional
    public Client creer(Client nouveau) {
        // Le constructeur de Client a déjà normalisé les valeurs comparées.
        if (clients.existeIdentite(nouveau.getNom(), nouveau.getPrenom(), nouveau.getDateNaissance())) {
            throw new ConflitException("Un client avec ce nom, ce prénom et cette date de naissance existe déjà.");
        }
        if (clients.existePermis(nouveau.getNumeroPermis())) {
            throw new ConflitException("Ce numéro de permis est déjà utilisé par un autre client.");
        }
        return delegue.creer(nouveau);
    }
}
