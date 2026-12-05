package co.edu.univalle.estadisticas.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import co.edu.univalle.estadisticas.model.Goleador;

public interface GoleadorRepository extends JpaRepository<Goleador, Long> {

    List<Goleador> findAllByOrderByGolesDescNombreAsc();
}
