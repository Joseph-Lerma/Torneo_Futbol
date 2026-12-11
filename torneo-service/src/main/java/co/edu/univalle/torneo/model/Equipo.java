package co.edu.univalle.torneo.model;

import jakarta.persistence.*;

@Entity
public class Equipo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String nombre;

    // Usuario del delegado responsable en Keycloak (RF-01). Al inscribir con su correo, torneo-service
    // le crea la cuenta con equipo_id = id de este equipo (bitácora 2026-12-11). La frontera del delegado
    // no usa este campo: el permiso sale del claim equipo_id del token (RQ-03).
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
