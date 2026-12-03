package co.edu.univalle.estadisticas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import co.edu.univalle.estadisticas.dominio.FilaTabla;

/** Fila de la tabla de posiciones guardada ya calculada (tabla materializada, RQ-01). */
@Entity
public class PosicionEquipo {

    @Id
    private Long equipoId;

    @Column(nullable = false)
    private String equipo;

    private int jugados;
    private int ganados;
    private int empatados;
    private int perdidos;
    private int golesAFavor;
    private int golesEnContra;

    protected PosicionEquipo() {}

    public PosicionEquipo(Long equipoId, String equipo) {
        this.equipoId = equipoId;
        this.equipo = equipo;
    }

    /** La fila del dominio, para sumar un partido con las mismas reglas de CalculadoraTabla. */
    public FilaTabla aFila() {
        return new FilaTabla(equipo, jugados, ganados, empatados, perdidos, golesAFavor, golesEnContra);
    }

    public void actualizar(FilaTabla fila) {
        this.jugados = fila.jugados();
        this.ganados = fila.ganados();
        this.empatados = fila.empatados();
        this.perdidos = fila.perdidos();
        this.golesAFavor = fila.golesAFavor();
        this.golesEnContra = fila.golesEnContra();
    }

    public Long getEquipoId() { return equipoId; }
    public String getEquipo() { return equipo; }
}
