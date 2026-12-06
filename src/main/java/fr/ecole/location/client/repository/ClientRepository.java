package fr.ecole.location.client.repository;

import java.util.List;

import fr.ecole.location.client.model.Client;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientRepository extends JpaRepository<Client, Long> {
    List<Client> findAllByOrderByNomAscPrenomAsc();
}
