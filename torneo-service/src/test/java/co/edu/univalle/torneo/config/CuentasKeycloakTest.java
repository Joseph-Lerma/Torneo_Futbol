package co.edu.univalle.torneo.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withCreatedEntity;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import co.edu.univalle.torneo.exception.ServicioNoDisponibleException;

/** La cuenta del delegado se crea en Keycloak con su rol, su equipo_id y una contraseña temporal. */
class CuentasKeycloakTest {

    static final String KC = "http://keycloak:8080";
    static final String USUARIOS = KC + "/admin/realms/torneo/users";
    static final String ID = "4f1c2b7e-0000-4000-8000-000000000001";

    MockRestServiceServer keycloak;
    CuentasKeycloak cuentas;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        keycloak = MockRestServiceServer.bindTo(builder).build();
        cuentas = new CuentasKeycloak(builder, KC, "torneo", "torneo-service", "secreto");
    }

    @Test
    void creaElUsuarioConEquipoYContrasenaTemporalYLeDaElRolDelegado() {
        esperaToken();
        keycloak.expect(requestTo(USUARIOS)).andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer abc"))
                .andExpect(jsonPath("$.username").value("ana"))
                .andExpect(jsonPath("$.email").value("ana@correo.co"))
                .andExpect(jsonPath("$.attributes.equipo_id[0]").value("7"))
                .andExpect(jsonPath("$.credentials[0].temporary").value(true))
                .andRespond(withCreatedEntity(URI.create(USUARIOS + "/" + ID)));
        keycloak.expect(requestTo(KC + "/admin/realms/torneo/roles/delegado")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"id\":\"r1\",\"name\":\"delegado\"}", MediaType.APPLICATION_JSON));
        keycloak.expect(requestTo(USUARIOS + "/" + ID + "/role-mappings/realm")).andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$[0].name").value("delegado"))
                .andRespond(withNoContent());

        CuentasKeycloak.CuentaCreada cuenta = cuentas.crearDelegado("ana", "ana@correo.co", 7L);

        assertThat(cuenta.usuarioId()).isEqualTo(ID);
        assertThat(cuenta.usuario()).isEqualTo("ana");
        assertThat(cuenta.contrasenaTemporal()).hasSize(12).matches("[A-Za-z2-9]+");
        keycloak.verify();
    }

    @Test
    void usuarioRepetidoEsUnConflicto() {
        esperaToken();
        keycloak.expect(requestTo(USUARIOS)).andRespond(withStatus(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"errorMessage\":\"User exists with same username\"}"));

        ReglaDeNegocioException e = assertThrows(ReglaDeNegocioException.class,
                () -> cuentas.crearDelegado("ana", "ana@correo.co", 7L));
        assertThat(e.getMessage()).contains("nombre de usuario");
    }

    @Test
    void correoRepetidoEsUnConflicto() {
        esperaToken();
        keycloak.expect(requestTo(USUARIOS)).andRespond(withStatus(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"errorMessage\":\"User exists with same email\"}"));

        ReglaDeNegocioException e = assertThrows(ReglaDeNegocioException.class,
                () -> cuentas.crearDelegado("ana", "ana@correo.co", 7L));
        assertThat(e.getMessage()).contains("correo");
    }

    @Test
    void siFallaElRolSeBorraElUsuarioCreado() {
        esperaToken();
        keycloak.expect(requestTo(USUARIOS)).andRespond(withCreatedEntity(URI.create(USUARIOS + "/" + ID)));
        keycloak.expect(requestTo(KC + "/admin/realms/torneo/roles/delegado")).andRespond(withServerError());
        keycloak.expect(requestTo(USUARIOS + "/" + ID)).andExpect(method(HttpMethod.DELETE)).andRespond(withNoContent());

        assertThrows(ServicioNoDisponibleException.class, () -> cuentas.crearDelegado("ana", "ana@correo.co", 7L));
        keycloak.verify();
    }

    @Test
    void secretoEquivocadoNoSeConfundeConUnConflicto() {
        keycloak.expect(requestTo(KC + "/realms/torneo/protocol/openid-connect/token"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThrows(ServicioNoDisponibleException.class, () -> cuentas.crearDelegado("ana", "ana@correo.co", 7L));
    }

    @Test
    void eliminarBorraElUsuario() {
        esperaToken();
        keycloak.expect(requestTo(USUARIOS + "/" + ID)).andExpect(method(HttpMethod.DELETE)).andRespond(withNoContent());

        cuentas.eliminar(ID);
        keycloak.verify();
    }

    @Test
    void lasContrasenasTemporalesNoSeRepiten() {
        assertThat(cuentas.contrasenaTemporal()).isNotEqualTo(cuentas.contrasenaTemporal());
    }

    private void esperaToken() {
        keycloak.expect(requestTo(KC + "/realms/torneo/protocol/openid-connect/token"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().formDataContains(java.util.Map.of(
                        "grant_type", "client_credentials", "client_id", "torneo-service", "client_secret", "secreto")))
                .andRespond(withSuccess("{\"access_token\":\"abc\"}", MediaType.APPLICATION_JSON));
    }
}
