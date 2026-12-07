package co.edu.univalle.torneo.config;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** T-07: pide a estadisticas-service, por HTTP, la posición de un equipo. Nunca lee su base de datos. */
@Component
public class EstadisticasCliente {

    /** Lo que se usa de la fila de la tabla que devuelve estadisticas-service. */
    public record PosicionEnTabla(int posicion, int puntos) {}

    private final RestClient http;

    public EstadisticasCliente(@Value("${estadisticas.url}") String url) {
        this.http = RestClient.builder()
                .baseUrl(url)
                .requestInterceptor((peticion, cuerpo, ejecucion) -> {
                    // reenvía el mismo token con que llegó la petición original, si trae uno
                    if (SecurityContextHolder.getContext().getAuthentication() != null
                            && SecurityContextHolder.getContext().getAuthentication().getPrincipal() instanceof Jwt jwt) {
                        peticion.getHeaders().set(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.getTokenValue());
                    }
                    return ejecucion.execute(peticion, cuerpo);
                })
                .build();
    }

    /** Vacío si el equipo todavía no tiene partidos en la tabla. */
    public Optional<PosicionEnTabla> posicion(Long equipoId) {
        return http.get().uri("/api/tabla/{id}", equipoId).exchange((peticion, respuesta) -> {
            if (respuesta.getStatusCode().value() == 404) {
                return Optional.<PosicionEnTabla>empty();
            }
            if (respuesta.getStatusCode().isError()) {
                throw new IllegalStateException("estadisticas-service respondió " + respuesta.getStatusCode());
            }
            return Optional.ofNullable(respuesta.bodyTo(PosicionEnTabla.class));
        });
    }
}
