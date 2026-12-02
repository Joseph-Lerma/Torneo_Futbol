package co.edu.univalle.torneo.model;

import jakarta.persistence.*;

@Entity
public class Equipo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String nombre;

    private String delegado;     // usuario de Keycloak del delegado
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
