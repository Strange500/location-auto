package fr.ecole.location.vehicule.repository;

import java.util.List;
import java.util.Optional;

import fr.ecole.location.vehicule.model.Vehicule;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface VehiculeRepository extends JpaRepository<Vehicule, Long> {
    List<Vehicule> findAllByOrderByMarqueAscModeleAscImmatriculationAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vehicule v where v.id = :id")
    Optional<Vehicule> verrouiller(Long id);
}
