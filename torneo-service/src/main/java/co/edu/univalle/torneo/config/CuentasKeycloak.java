package co.edu.univalle.torneo.config;

import java.net.URI;
import java.net.http.HttpClient;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import co.edu.univalle.torneo.exception.ServicioNoDisponibleException;

/**
 * Crea en Keycloak la cuenta del delegado de un equipo: usuario, correo, rol delegado,
 * atributo equipo_id (sale en el token como claim) y una contraseña temporal que Keycloak
 * obliga a cambiar en el primer ingreso. La identidad sigue siendo de Keycloak: aquí no se
 * guarda ninguna contraseña.
 *
 * Usa la cuenta de servicio del cliente torneo-service (realm.json), que solo tiene
 * manage-users y view-realm.
 */
@Component
public class CuentasKeycloak {

    /** Lo que el organizador necesita entregarle al delegado. */
    public record CuentaCreada(String usuarioId, String usuario, String contrasenaTemporal) {}

    private static final Logger log = LoggerFactory.getLogger(CuentasKeycloak.class);
    static final Duration ESPERA_MAXIMA = Duration.ofSeconds(5);
    private static final String ROL_DELEGADO = "delegado";
    // sin 0/O, 1/l/I para que se pueda dictar sin confusiones
    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final int LARGO_CONTRASENA = 12;

    private final RestClient http;
    private final String realm;
    private final String clienteId;
    private final String secreto;
    private final SecureRandom azar = new SecureRandom();

    @Autowired
    public CuentasKeycloak(
            @Value("${keycloak.admin.url}") String url,
            @Value("${keycloak.admin.realm}") String realm,
            @Value("${keycloak.admin.cliente-id}") String clienteId,
            @Value("${keycloak.admin.secreto}") String secreto) {
        this(RestClient.builder().requestFactory(fabricaConEspera()), url, realm, clienteId, secreto);
    }

    /** Recibe el builder para que las pruebas puedan simular a Keycloak. */
    CuentasKeycloak(
            RestClient.Builder builder,
            String url, String realm, String clienteId, String secreto) {
        this.http = builder.baseUrl(url).build();
        this.realm = realm;
        this.clienteId = clienteId;
        this.secreto = secreto;
    }

    private static JdkClientHttpRequestFactory fabricaConEspera() {
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(ESPERA_MAXIMA).build());
        fabrica.setReadTimeout(ESPERA_MAXIMA);
        return fabrica;
    }

    /**
     * Crea el usuario y le asigna el rol delegado. Si Keycloak rechaza el usuario o el correo
     * por repetido, lanza ReglaDeNegocioException (409); si Keycloak no responde,
     * ServicioNoDisponibleException (503). Si falla la asignación del rol, borra el usuario
     * para no dejar cuentas a medias.
     */
    public CuentaCreada crearDelegado(String usuario, String correo, Long equipoId) {
        try {
            String token = token();
            String contrasena = contrasenaTemporal();
            String id = crearUsuario(token, usuario, correo, equipoId, contrasena);
            try {
                asignarRolDelegado(token, id);
            } catch (RuntimeException e) {
                deshacer(token, id);
                throw e;
            }
            log.info("Cuenta de delegado '{}' creada en Keycloak para el equipo {}", usuario, equipoId);
            return new CuentaCreada(id, usuario, contrasena);
        } catch (HttpClientErrorException e) {
            throw rechazo(e);
        } catch (RestClientException e) {
            log.warn("Keycloak no respondió al crear la cuenta de '{}': {}", usuario, e.getMessage());
            throw new ServicioNoDisponibleException(
                    "Keycloak no respondió; el equipo no se inscribió. Intente de nuevo.");
        }
    }

    /** Deshace una cuenta creada (por ejemplo, si la inscripción del equipo no se guardó). */
    public void eliminar(String usuarioId) {
        try {
            deshacer(token(), usuarioId);
        } catch (RestClientException e) {
            log.error("No se pudo borrar en Keycloak el usuario {}; bórrelo a mano: {}", usuarioId, e.getMessage());
        }
    }

    private void deshacer(String token, String usuarioId) {
        try {
            borrar(token, usuarioId);
            log.info("Usuario {} borrado de Keycloak (la inscripción no se completó)", usuarioId);
        } catch (RestClientException e) {
            log.error("No se pudo borrar en Keycloak el usuario {}; bórrelo a mano: {}", usuarioId, e.getMessage());
        }
    }

    private String token() {
        var formulario = new LinkedMultiValueMap<String, String>();
        formulario.add("grant_type", "client_credentials");
        formulario.add("client_id", clienteId);
        formulario.add("client_secret", secreto);
        Map<?, ?> respuesta = http.post()
                .uri("/realms/{realm}/protocol/openid-connect/token", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(formulario)
                .retrieve()
                .body(Map.class);
        if (respuesta == null || !(respuesta.get("access_token") instanceof String token)) {
            throw new RestClientException("Keycloak no entregó el token de la cuenta de servicio");
        }
        return token;
    }

    private String crearUsuario(String token, String usuario, String correo, Long equipoId, String contrasena) {
        Map<String, Object> cuerpo = Map.of(
                "username", usuario,
                "email", correo,
                "enabled", true,
                "attributes", Map.of("equipo_id", List.of(String.valueOf(equipoId))),
                "credentials", List.of(Map.of("type", "password", "value", contrasena, "temporary", true)));
        URI ubicacion = http.post()
                .uri("/admin/realms/{realm}/users", realm)
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpo)
                .retrieve()
                .toBodilessEntity()
                .getHeaders()
                .getLocation();
        if (ubicacion == null) {
            throw new RestClientException("Keycloak creó el usuario pero no devolvió su id");
        }
        String ruta = ubicacion.getPath();
        return ruta.substring(ruta.lastIndexOf('/') + 1);
    }

    private void asignarRolDelegado(String token, String usuarioId) {
        Map<?, ?> rol = http.get()
                .uri("/admin/realms/{realm}/roles/{rol}", realm, ROL_DELEGADO)
                .headers(h -> h.setBearerAuth(token))
                .retrieve()
                .body(Map.class);
        http.post()
                .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", realm, usuarioId)
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(List.of(rol))
                .retrieve()
                .toBodilessEntity();
    }

    private void borrar(String token, String usuarioId) {
        http.delete()
                .uri("/admin/realms/{realm}/users/{id}", realm, usuarioId)
                .headers(h -> h.setBearerAuth(token))
                .retrieve()
                .toBodilessEntity();
    }

    String contrasenaTemporal() {
        StringBuilder sb = new StringBuilder(LARGO_CONTRASENA);
        for (int i = 0; i < LARGO_CONTRASENA; i++) {
            sb.append(ALFABETO.charAt(azar.nextInt(ALFABETO.length())));
        }
        return sb.toString();
    }

    /** Traduce el rechazo de Keycloak a un error para el organizador. */
    private static RuntimeException rechazo(HttpClientErrorException e) {
        int estado = e.getStatusCode().value();
        if (estado == 409) {
            return new ReglaDeNegocioException(e.getResponseBodyAsString().contains("email")
                    ? "Ya existe en Keycloak un usuario con ese correo"
                    : "Ya existe en Keycloak un usuario con ese nombre de usuario");
        }
        if (estado == 401 || estado == 403) {
            log.error("La cuenta de servicio torneo-service no tiene acceso a Keycloak ({}): revise el secreto y sus roles", estado);
            return new ServicioNoDisponibleException(
                    "torneo-service no tiene permiso para crear cuentas en Keycloak; el equipo no se inscribió");
        }
        return new ReglaDeNegocioException("Keycloak rechazó la cuenta del delegado: " + e.getResponseBodyAsString());
    }
}
