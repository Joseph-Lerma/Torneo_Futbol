package co.edu.univalle.torneo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import co.edu.univalle.torneo.model.Gol;
import co.edu.univalle.torneo.model.Partido;

public interface GolRepository extends JpaRepository<Gol, Long> {

    void deleteByPartido(Partido partido);
}
