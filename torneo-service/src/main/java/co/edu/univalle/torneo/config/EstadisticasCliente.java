package co.edu.univalle.torneo.config;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** T-07: pide a estadisticas-service, por HTTP, la posición de un equipo. Nunca lee su base de datos. */
@Component
public class EstadisticasCliente {

    /** Lo que se usa de la fila de la tabla que devuelve estadisticas-service. */
    public record PosicionEnTabla(int posicion, int puntos) {}

    private static final Logger log = LoggerFactory.getLogger(EstadisticasCliente.class);
    static final Duration ESPERA_MAXIMA = Duration.ofSeconds(2);

    private final RestClient http;

    public EstadisticasCliente(@Value("${estadisticas.url}") String url) {
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(ESPERA_MAXIMA).build());
        fabrica.setReadTimeout(ESPERA_MAXIMA);
        this.http = RestClient.builder()
                .requestFactory(fabrica)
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

    /**
     * Vacío si el equipo todavía no tiene partidos en la tabla, o si estadisticas-service no responde
     * en 2 s o falla: en ese caso el equipo se devuelve igual y el fallo queda en el log.
     */
    public Optional<PosicionEnTabla> posicion(Long equipoId) {
        try {
            return pedir(equipoId);
        } catch (RestClientException | IllegalStateException e) {
            log.warn("estadisticas-service no respondió la posición del equipo {}: {}", equipoId, e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<PosicionEnTabla> pedir(Long equipoId) {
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
