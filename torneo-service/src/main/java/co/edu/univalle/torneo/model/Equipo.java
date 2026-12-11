package co.edu.univalle.torneo.model;

import jakarta.persistence.*;

@Entity
public class Equipo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String nombre;

    // Delegado responsable (RF-01). Es informativo: la frontera del delegado no lo usa,
    // el permiso sale del claim equipo_id del token de Keycloak (RQ-03, ver bitácora 2026-12-10).
    private String delegado;
    private String escudoClave;  // clave del objeto en MinIO, nunca los bytes

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDelegado() { return delegado; }
    public void setDelegado(String delegado) { this.delegado = delegado; }
    public String getEscudoClave() { return escudoClave; }
    public void setEscudoClave(String escudoClave) { this.escudoClave = escudoClave; }
}
