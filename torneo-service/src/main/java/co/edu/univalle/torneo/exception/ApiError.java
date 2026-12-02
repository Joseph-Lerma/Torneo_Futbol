
package co.edu.univalle.torneo.exception;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        int status,
        String error,
        String mensaje,
        Map<String, String> detalles,
        Instant fecha
) {}
