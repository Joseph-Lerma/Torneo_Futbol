package co.edu.univalle.estadisticas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import co.edu.univalle.estadisticas.model.PartidoAplicado;

public interface PartidoAplicadoRepository extends JpaRepository<PartidoAplicado, Long> {

    boolean existsByPartidoIdAndVersion(Long partidoId, int version);
}
