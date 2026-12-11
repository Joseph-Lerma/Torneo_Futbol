package co.edu.univalle.torneo.dto;

/**
 * Respuesta de la inscripción. contrasenaTemporal solo viene si se creó la cuenta del delegado
 * en Keycloak: se muestra una vez al organizador y Keycloak obliga a cambiarla en el primer ingreso.
 */
public record EquipoInscritoResponse(Long id, String nombre, String delegado, boolean tieneEscudo,
                                     String correoDelegado, String contrasenaTemporal) {}
