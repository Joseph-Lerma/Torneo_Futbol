package co.edu.univalle.torneo;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import java.nio.charset.StandardCharsets;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** MockMvc con la seguridad real y tokens simulados, para no repetirlo en cada prueba de integración. */
final class MvcDePrueba {

    static final RequestPostProcessor ORGANIZADOR = jwt().authorities(new SimpleGrantedAuthority("ROLE_organizador"));

    private MvcDePrueba() {}

    /** Token de delegado con el equipo que Keycloak pone en el claim equipo_id. */
    static RequestPostProcessor delegadoDe(Long equipoId) {
        return jwt().jwt(j -> j.claim("equipo_id", String.valueOf(equipoId)))
                .authorities(new SimpleGrantedAuthority("ROLE_delegado"));
    }

    static MockMvc crear(WebApplicationContext contexto) {
        return MockMvcBuilders.webAppContextSetup(contexto)
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8)
                .apply(springSecurity())
                .build();
    }
}

