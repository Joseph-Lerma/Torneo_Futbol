package co.edu.univalle.torneo.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationEventPublisher;
import org.springframework.security.authorization.SpringAuthorizationEventPublisher;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/** Valida el JWT de Keycloak. Las consultas (GET) son públicas; todo lo demás pide sesión. */
@Configuration
@EnableMethodSecurity   // los roles de cada operación van con @PreAuthorize en los controladores
public class SeguridadConfig {

    @Bean
    SecurityFilterChain seguridad(HttpSecurity http, NoAutenticadoEntryPoint noAutenticado) throws Exception {
        http.csrf(c -> c.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.GET, "/api/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(rolesDelRealm()))
                        .authenticationEntryPoint(noAutenticado))
                .exceptionHandling(e -> e.authenticationEntryPoint(noAutenticado));
        return http.build();
    }

    /** Hace que los rechazos (de URL y de @PreAuthorize) se publiquen como eventos; los escucha RegistroRechazos. */
    @Bean
    AuthorizationEventPublisher publicadorDeRechazos(ApplicationEventPublisher eventos) {
        return new SpringAuthorizationEventPublisher(eventos);
    }

    @Bean
    JwtDecoder jwtDecoder(@Value("${seguridad.jwk-set-uri}") String jwkSetUri,
                          @Value("${seguridad.issuer}") String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${seguridad.origen-frontend}") String origen) {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(List.of(origen));
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/api/**", c);
        return fuente;
    }

    /** Keycloak pone los roles del realm en realm_access.roles; Spring los espera como ROLE_x. */
    private static JwtAuthenticationConverter rolesDelRealm() {
        JwtAuthenticationConverter convertidor = new JwtAuthenticationConverter();
        convertidor.setPrincipalClaimName("preferred_username");
        convertidor.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> realm = jwt.getClaimAsMap("realm_access");
            Collection<?> roles = realm == null ? List.of() : (Collection<?>) realm.getOrDefault("roles", List.of());
            return roles.stream()
                    .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                    .toList();
        });
        return convertidor;
    }
}
