package co.edu.univalle.torneo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import co.edu.univalle.torneo.model.Partido;

public interface PartidoRepository extends JpaRepository<Partido, Long> {}
