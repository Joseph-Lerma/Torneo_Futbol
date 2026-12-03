package co.edu.univalle.torneo.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import co.edu.univalle.torneo.model.Jugador;

public interface JugadorRepository extends JpaRepository<Jugador, Long> {
    boolean existsByEquipoIdAndNumero(Long equipoId, int numero);
    boolean existsByDocumento(String documento);
    List<Jugador> findByEquipoIdOrderByNumero(Long equipoId);
}
