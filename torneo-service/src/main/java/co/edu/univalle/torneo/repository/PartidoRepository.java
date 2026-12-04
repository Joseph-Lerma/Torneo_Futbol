package co.edu.univalle.torneo.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import co.edu.univalle.torneo.model.EstadoPartido;
import co.edu.univalle.torneo.model.Partido;

public interface PartidoRepository extends JpaRepository<Partido, Long> {

    /** RF-10: cada filtro es opcional; si llega null no filtra. */
    @Query("""
        SELECT p FROM Partido p
        WHERE (:jornada IS NULL OR p.jornada = :jornada)
          AND (:equipoId IS NULL OR p.local.id = :equipoId OR p.visitante.id = :equipoId)
          AND (:estado IS NULL OR p.estado = :estado)
    """)
    Page<Partido> buscar(@Param("jornada") Integer jornada,
                         @Param("equipoId") Long equipoId,
                         @Param("estado") EstadoPartido estado,
                         Pageable pageable);
}
