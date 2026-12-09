package fr.ecole.location.client.infrastructure;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientRepository extends JpaRepository<ClientEntity, Long> {
    List<ClientEntity> findAllByOrderByNomAscPrenomAsc();

    boolean existsByNomIgnoreCaseAndPrenomIgnoreCaseAndDateNaissance(String nom, String prenom, LocalDate dateNaissance);

    boolean existsByNumeroPermis(String numeroPermis);
}
