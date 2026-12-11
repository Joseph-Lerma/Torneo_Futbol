package co.edu.univalle.estadisticas.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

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

    /** El evento tal como llegó (JSON): con él se deshace este resultado si luego se corrige. */
    @Column(columnDefinition = "text")
    private String evento;

    protected PartidoAplicado() {}

    public PartidoAplicado(Long partidoId, int version, String evento) {
        this.partidoId = partidoId;
        this.version = version;
        this.evento = evento;
    }

    public Long getPartidoId() { return partidoId; }
    public int getVersion() { return version; }
    public String getEvento() { return evento; }
}
