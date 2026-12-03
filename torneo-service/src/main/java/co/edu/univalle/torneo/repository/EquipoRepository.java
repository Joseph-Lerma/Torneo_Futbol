package co.edu.univalle.torneo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import co.edu.univalle.torneo.model.Equipo;

public interface EquipoRepository extends JpaRepository<Equipo, Long> {
    boolean existsByNombreIgnoreCase(String nombre);
}
