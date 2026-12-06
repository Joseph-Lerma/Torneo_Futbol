package co.edu.univalle.estadisticas.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import co.edu.univalle.estadisticas.model.PartidoAplicado;

public interface PartidoAplicadoRepository extends JpaRepository<PartidoAplicado, Long> {

    /** La última versión aplicada de un partido. */
    Optional<PartidoAplicado> findTopByPartidoIdOrderByVersionDesc(Long partidoId);
}
