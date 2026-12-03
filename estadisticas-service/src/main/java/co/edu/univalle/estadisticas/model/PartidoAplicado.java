package co.edu.univalle.estadisticas.model;

import java.time.Instant;
import jakarta.persistence.*;

/** Cada (partido, versión) ya sumado a la tabla. La restricción única frena un duplicado aunque lleguen dos a la vez. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"partido_id", "version"}))
public class PartidoAplicado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "partido_id", nullable = false)
    private Long partidoId;

    @Column(nullable = false)
    private int version;

    private Instant aplicadoEn = Instant.now();

    protected PartidoAplicado() {}

    public PartidoAplicado(Long partidoId, int version) {
        this.partidoId = partidoId;
        this.version = version;
    }

    public Long getPartidoId() { return partidoId; }
    public int getVersion() { return version; }
}
