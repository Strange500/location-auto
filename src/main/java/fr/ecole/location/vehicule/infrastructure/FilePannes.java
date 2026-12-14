package fr.ecole.location.vehicule.infrastructure;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

import fr.ecole.location.vehicule.model.VehiculeEnPanneEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class FilePannes {
    private final JdbcTemplate jdbc;

    public FilePannes(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void ajouter(VehiculeEnPanneEvent panne) {
        jdbc.update("INSERT INTO panne_a_traiter (vehicule_id, survenue_le) VALUES (?, ?)",
                panne.vehiculeId(), Timestamp.from(panne.survenueLe()));
    }

    public boolean contient(long vehiculeId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM panne_a_traiter WHERE vehicule_id = ?)", Boolean.class, vehiculeId));
    }

    public List<Long> vehiculesEnAttente() {
        return jdbc.queryForList("SELECT vehicule_id FROM panne_a_traiter ORDER BY survenue_le", Long.class);
    }

    /** Le retrait est annulé si le traitement métier échoue dans la même transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<VehiculeEnPanneEvent> retirer(long vehiculeId) {
        return jdbc.query("""
                DELETE FROM panne_a_traiter WHERE vehicule_id = ?
                RETURNING vehicule_id, survenue_le
                """, (rs, i) -> new VehiculeEnPanneEvent(rs.getLong(1), rs.getTimestamp(2).toInstant()),
                vehiculeId).stream().findFirst();
    }
}
