package fr.ecole.location.contrat;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ContratRepository extends JpaRepository<Contrat, Long> {
    @EntityGraph(attributePaths = {"client", "vehicule"})
    List<Contrat> findAllByOrderByDebutPrevuDescIdDesc();

    @Query("select c.vehicule.id from Contrat c where c.id = :contratId")
    Optional<Long> trouverVehiculeId(Long contratId);

    boolean existsByVehiculeIdAndStatutInAndDebutPrevuLessThanAndFinPrevueGreaterThan(
            Long vehiculeId, Collection<StatutContrat> statuts, Instant fin, Instant debut);

    Optional<Contrat> findByVehiculeIdAndStatutIn(Long vehiculeId, Collection<StatutContrat> statuts);

    List<Contrat> findByVehiculeIdAndStatut(Long vehiculeId, StatutContrat statut);

    List<Contrat> findByVehiculeIdAndStatutAndDebutPrevuBetween(
            Long vehiculeId, StatutContrat statut, Instant debut, Instant fin);

    boolean existsByVehiculeIdAndStatutAndMotifAnnulationAndDepartReelIsNotNullAndRetourReelIsNull(
            Long vehiculeId, StatutContrat statut, MotifAnnulation motif);
}
