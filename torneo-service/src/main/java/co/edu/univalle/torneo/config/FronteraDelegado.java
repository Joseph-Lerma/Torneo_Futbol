package co.edu.univalle.torneo.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import co.edu.univalle.torneo.repository.JugadorRepository;

/**
 * HU-13: un delegado solo escribe en su propio equipo. El equipo sale del token (claim equipo_id de Keycloak),
 * nunca de la petición; se usa desde @PreAuthorize como @frontera.
 */
@Component("frontera")
public class FronteraDelegado {

    private final JugadorRepository jugadores;

    public FronteraDelegado(JugadorRepository jugadores) {
        this.jugadores = jugadores;
    }

    public boolean esSuEquipo(Long equipoId, Authentication auth) {
        return auth.getPrincipal() instanceof Jwt jwt
                && equipoId != null
                && equipoId.toString().equals(jwt.getClaimAsString("equipo_id"));
    }

    /** Si el jugador no existe se deja pasar, para que el servicio responda 404 como a cualquiera. */
    public boolean esSuJugador(Long jugadorId, Authentication auth) {
        return jugadores.findById(jugadorId)
                .map(j -> esSuEquipo(j.getEquipo().getId(), auth))
                .orElse(true);
    }
}
