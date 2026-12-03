package co.edu.univalle.torneo.model;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
public class Partido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int jornada;

    @ManyToOne(optional = false)
    private Equipo local;

    @ManyToOne(optional = false)
    private Equipo visitante;

    private LocalDateTime fechaHora;   // null hasta que se programe (Sprint 3)
    private String escenario;

    @Enumerated(EnumType.STRING)
    private EstadoPartido estado = EstadoPartido.PROGRAMADO;

    private Integer golesLocal;        // null hasta que haya resultado
    private Integer golesVisitante;
    private int version = 0;           // sube con cada resultado o corrección

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public int getJornada() { return jornada; }
    public void setJornada(int jornada) { this.jornada = jornada; }
    public Equipo getLocal() { return local; }
    public void setLocal(Equipo local) { this.local = local; }
    public Equipo getVisitante() { return visitante; }
    public void setVisitante(Equipo visitante) { this.visitante = visitante; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public void setFechaHora(LocalDateTime fechaHora) { this.fechaHora = fechaHora; }
    public String getEscenario() { return escenario; }
    public void setEscenario(String escenario) { this.escenario = escenario; }
    public EstadoPartido getEstado() { return estado; }
    public void setEstado(EstadoPartido estado) { this.estado = estado; }
    public Integer getGolesLocal() { return golesLocal; }
    public void setGolesLocal(Integer golesLocal) { this.golesLocal = golesLocal; }
    public Integer getGolesVisitante() { return golesVisitante; }
    public void setGolesVisitante(Integer golesVisitante) { this.golesVisitante = golesVisitante; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
}
