package fr.ecole.location.contrat.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import fr.ecole.location.contrat.model.Contrat;
import fr.ecole.location.contrat.model.MotifAnnulation;
import fr.ecole.location.contrat.model.StatutContrat;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ContratRepository extends JpaRepository<Contrat, Long> {
    @EntityGraph(attributePaths = {"client", "vehicule"})
    List<Contrat> findAllByOrderByDebutPrevuDescIdDesc();

    @Query("select c.vehicule.id from Contrat c where c.id = :contratId")
    Optional<Long> trouverVehiculeId(Long contratId);

    @Query("""
            select actif.vehicule.id
            from Contrat actif
            where actif.vehicule.etat = fr.ecole.location.vehicule.model.EtatVehicule.EN_LOCATION
              and actif.finPrevue <= :maintenant
              and (
                actif.statut = fr.ecole.location.contrat.model.StatutContrat.EN_COURS
                or (actif.statut = fr.ecole.location.contrat.model.StatutContrat.EN_RETARD and exists (
                    select 1 from Contrat suivant
                    where suivant.vehicule = actif.vehicule
                      and suivant.statut = fr.ecole.location.contrat.model.StatutContrat.EN_ATTENTE
                      and suivant.debutPrevu between actif.finPrevue and :maintenant
                ))
              )
            """)
    List<Long> trouverVehiculesAvecEcheance(Instant maintenant);

    boolean existsByVehiculeIdAndStatutInAndDebutPrevuLessThanAndFinPrevueGreaterThan(
            Long vehiculeId, Collection<StatutContrat> statuts, Instant fin, Instant debut);

    Optional<Contrat> findByVehiculeIdAndStatutIn(Long vehiculeId, Collection<StatutContrat> statuts);

    List<Contrat> findByVehiculeIdAndStatut(Long vehiculeId, StatutContrat statut);

    List<Contrat> findByVehiculeIdAndStatutAndDebutPrevuBetween(
            Long vehiculeId, StatutContrat statut, Instant debut, Instant fin);

    boolean existsByVehiculeIdAndStatutAndMotifAnnulationAndDepartReelIsNotNullAndRetourReelIsNull(
            Long vehiculeId, StatutContrat statut, MotifAnnulation motif);
}
