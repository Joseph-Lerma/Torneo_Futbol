package co.edu.univalle.torneo.config;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.event.AuthorizationDeniedEvent;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

/**
 * HU-13 / SCRUM-99: cada petición rechazada queda en el log con usuario, operación, recurso y fecha.
 * Spring Security publica un AuthorizationDeniedEvent tanto si falta el token (401) como si el rol
 * o el equipo no corresponden (403, @PreAuthorize).
 */
@Component
public class RegistroRechazos {

    private static final Logger log = LoggerFactory.getLogger("seguridad.rechazos");

    @EventListener
    public void alRechazar(AuthorizationDeniedEvent<?> evento) {
        Authentication quien = evento.getAuthentication().get();
        boolean anonimo = quien == null || quien instanceof AnonymousAuthenticationToken;
        HttpServletRequest peticion = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        log.warn("Acceso rechazado {} usuario={} operacion={} recurso={} fecha={}",
                anonimo ? 401 : 403, anonimo ? "anonimo" : quien.getName(),
                peticion.getMethod(), peticion.getRequestURI(), Instant.now());
    }
}
