package co.edu.univalle.torneo.model;

import jakarta.persistence.*;

/** Un gol de un partido y el jugador que lo marcó (RF-06). */
@Entity
public class Gol {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Partido partido;

    @ManyToOne(optional = false)
    private Jugador jugador;

    protected Gol() {}

    public Gol(Partido partido, Jugador jugador) {
        this.partido = partido;
        this.jugador = jugador;
    }

    public Long getId() { return id; }
    public Partido getPartido() { return partido; }
    public Jugador getJugador() { return jugador; }
}
