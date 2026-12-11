package co.edu.univalle.torneo.exception;

/** Un servicio del que depende la operación (por ejemplo Keycloak) no respondió: 503. */
public class ServicioNoDisponibleException extends RuntimeException {

    public ServicioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
