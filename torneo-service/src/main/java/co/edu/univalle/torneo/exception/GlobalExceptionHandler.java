
package co.edu.univalle.torneo.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // Validación del cuerpo de la petición
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validacionBody(
            MethodArgumentNotValidException ex) {

        Map<String, String> detalles = new LinkedHashMap<>();

        ex.getBindingResult().getFieldErrors()
                .forEach(e -> detalles.putIfAbsent(
                        e.getField(), e.getDefaultMessage()));

        return construir(
                HttpStatus.BAD_REQUEST,
                "Datos de entrada inválidos",
                detalles
        );
    }

    // Validación de parámetros
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> validacionParametros(
            ConstraintViolationException ex) {

        Map<String, String> detalles = new LinkedHashMap<>();

        ex.getConstraintViolations().forEach(v ->
                detalles.put(
                        v.getPropertyPath().toString(),
                        v.getMessage()
                )
        );

        return construir(
                HttpStatus.BAD_REQUEST,
                "Parámetros inválidos",
                detalles
        );
    }

    // JSON mal formado
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> jsonIlegible(
            HttpMessageNotReadableException ex) {

        return construir(
                HttpStatus.BAD_REQUEST,
                "Cuerpo de la petición ilegible",
                Map.of()
        );
    }

    // Recurso inexistente
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ApiError> noEncontrado(
            RecursoNoEncontradoException ex) {

        return construir(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                Map.of()
        );
    }

    // Regla de negocio incumplida
    @ExceptionHandler(ReglaDeNegocioException.class)
    public ResponseEntity<ApiError> reglaDeNegocio(
            ReglaDeNegocioException ex) {

        return construir(
                HttpStatus.CONFLICT,
                ex.getMessage(),
                Map.of()
        );
    }

    // Keycloak u otro servicio necesario no respondió
    @ExceptionHandler(ServicioNoDisponibleException.class)
    public ResponseEntity<ApiError> servicioNoDisponible(
            ServicioNoDisponibleException ex) {

        return construir(
                HttpStatus.SERVICE_UNAVAILABLE,
                ex.getMessage(),
                Map.of()
        );
    }

    // Token válido pero sin el rol que pide la operación (@PreAuthorize)
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> sinPermiso(AccessDeniedException ex) {

        return construir(
                HttpStatus.FORBIDDEN,
                "No tiene permiso para esta operación",
                Map.of()
        );
    }

    // Errores no contemplados
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> inesperado(Exception ex) {

        // Respetar códigos HTTP de errores estándar de Spring
        if (ex instanceof ErrorResponse er) {
            HttpStatus status = HttpStatus.valueOf(
                    er.getStatusCode().value()
            );

            return construir(
                    status,
                    status.getReasonPhrase(),
                    Map.of()
            );
        }

        log.error("Error inesperado", ex);

        return construir(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno del servidor",
                Map.of()
        );
    }

    // Construcción uniforme de las respuestas
    private ResponseEntity<ApiError> construir(
            HttpStatus status,
            String mensaje,
            Map<String, String> detalles) {

        ApiError error = new ApiError(
                status.value(),
                status.getReasonPhrase(),
                mensaje,
                detalles,
                Instant.now()
        );

        return ResponseEntity.status(status).body(error);
    }
}
