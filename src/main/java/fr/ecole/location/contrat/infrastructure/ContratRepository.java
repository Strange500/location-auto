package fr.ecole.location.contrat.infrastructure;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.contrat.model.StatutContrat;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ContratRepository extends JpaRepository<ContratEntity, Long> {
    @EntityGraph(attributePaths = {"client", "vehicule"})
    List<ContratEntity> findAllByOrderByDebutPrevuDescIdDesc();

    @Query("select c.vehicule.id from ContratEntity c where c.id = :contratId")
    Optional<Long> trouverVehiculeId(Long contratId);

    @Query("""
            select actif.vehicule.id
            from ContratEntity actif
            where actif.vehicule.etat = fr.ecole.location.vehicule.model.EtatVehicule.EN_LOCATION
              and actif.finPrevue <= :maintenant
              and (
                actif.statut = fr.ecole.location.contrat.model.StatutContrat.EN_COURS
                or (actif.statut = fr.ecole.location.contrat.model.StatutContrat.EN_RETARD and exists (
                    select 1 from ContratEntity suivant
                    where suivant.vehicule = actif.vehicule
                      and suivant.statut = fr.ecole.location.contrat.model.StatutContrat.EN_ATTENTE
                      and suivant.debutPrevu between actif.finPrevue and :maintenant
                ))
              )
            """)
    List<Long> trouverVehiculesAvecEcheance(Instant maintenant);

    boolean existsByVehiculeIdAndStatutInAndDebutPrevuLessThanAndFinPrevueGreaterThan(
            Long vehiculeId, Collection<StatutContrat> statuts, Instant fin, Instant debut);

    Optional<ContratEntity> findByVehiculeIdAndStatutIn(Long vehiculeId, Collection<StatutContrat> statuts);

    List<ContratEntity> findByVehiculeIdAndStatut(Long vehiculeId, StatutContrat statut);

    List<ContratEntity> findByVehiculeIdAndStatutAndDebutPrevuBetween(
            Long vehiculeId, StatutContrat statut, Instant debut, Instant fin);

    boolean existsByVehiculeIdAndStatutAndMotifAnnulationAndDepartReelIsNotNullAndRetourReelIsNull(
            Long vehiculeId, StatutContrat statut, MotifAnnulation motif);
}
