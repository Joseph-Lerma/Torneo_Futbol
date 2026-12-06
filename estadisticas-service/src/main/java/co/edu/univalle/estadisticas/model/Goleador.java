package co.edu.univalle.estadisticas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Fila de la tabla de goleadores (RF-09), guardada igual que la de posiciones. */
@Entity
public class Goleador {

    @Id
    private Long jugadorId;

    @Column(nullable = false)
    private String nombre;

    private int numero;
    private Long equipoId;
    private String equipo;
    private int goles;

    protected Goleador() {}

    public Goleador(Long jugadorId, String nombre, int numero, Long equipoId, String equipo) {
        this.jugadorId = jugadorId;
        this.nombre = nombre;
        this.numero = numero;
        this.equipoId = equipoId;
        this.equipo = equipo;
    }

    public void sumarGol() {
        goles++;
    }

    public void quitarGol() {
        goles--;
    }

    public Long getJugadorId() { return jugadorId; }
    public String getNombre() { return nombre; }
    public int getNumero() { return numero; }
    public Long getEquipoId() { return equipoId; }
    public String getEquipo() { return equipo; }
    public int getGoles() { return goles; }
}
