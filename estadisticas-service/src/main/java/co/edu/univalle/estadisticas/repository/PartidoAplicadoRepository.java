package co.edu.univalle.estadisticas.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import co.edu.univalle.estadisticas.model.PartidoAplicado;

public interface PartidoAplicadoRepository extends JpaRepository<PartidoAplicado, Long> {

    /** La última versión aplicada de un partido. */
    Optional<PartidoAplicado> findTopByPartidoIdOrderByVersionDesc(Long partidoId);

    /** La última versión de cada partido: lo que recorre la tabla de contraste (T-12). */
    @Query("""
        SELECT a FROM PartidoAplicado a
        WHERE a.version = (SELECT MAX(b.version) FROM PartidoAplicado b WHERE b.partidoId = a.partidoId)
    """)
    List<PartidoAplicado> findUltimasVersiones();
}
