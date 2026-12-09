package fr.ecole.location.vehicule.infrastructure;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface VehiculeRepository extends JpaRepository<VehiculeEntity, Long> {
    List<VehiculeEntity> findAllByOrderByMarqueAscModeleAscImmatriculationAsc();

    boolean existsByImmatriculation(String immatriculation);

    /** Verrou d'écriture sur la ligne : sérialise les opérations concurrentes sur un même véhicule. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from VehiculeEntity v where v.id = :id")
    Optional<VehiculeEntity> verrouiller(Long id);
}
