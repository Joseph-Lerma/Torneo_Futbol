
package co.edu.univalle.torneo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import co.edu.univalle.torneo.model.Equipo;

public interface EquipoRepository extends JpaRepository<Equipo, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    @Query("""
        SELECT e FROM Equipo e
        WHERE (
            SELECT COUNT(j)
            FROM Jugador j
            WHERE j.equipo = e
        ) >= :minimo
    """)
    List<Equipo> findHabilitados(@Param("minimo") long minimo);
}

