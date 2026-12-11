package co.edu.univalle.torneo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

import co.edu.univalle.torneo.config.CuentasKeycloak;
import co.edu.univalle.torneo.config.CuentasKeycloak.CuentaCreada;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import co.edu.univalle.torneo.repository.EquipoRepository;

/**
 * Al inscribir un equipo con el correo del delegado, torneo-service crea su cuenta en Keycloak
 * (aquí simulado) con el id del equipo nuevo. Si Keycloak la rechaza, el equipo no queda inscrito.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CuentaDelegadoTests {

    @Autowired WebApplicationContext contexto;
    @Autowired EquipoRepository equipos;
    @MockitoBean CuentasKeycloak cuentas;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MvcDePrueba.crear(contexto);
    }

    @Test
    void conCorreoSeCreaLaCuentaYSeDevuelveLaContrasenaTemporal() throws Exception {
        when(cuentas.crearDelegado(eq("ana"), eq("ana@correo.co"), anyLong()))
                .thenReturn(new CuentaCreada("u-1", "ana", "Temporal2345"));
        String nombre = "Con cuenta " + System.nanoTime();

        String cuerpo = inscribir(nombre, "Ana", "ana@correo.co")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.delegado").value("ana"))
                .andExpect(jsonPath("$.correoDelegado").value("ana@correo.co"))
                .andExpect(jsonPath("$.contrasenaTemporal").value("Temporal2345"))
                .andReturn().getResponse().getContentAsString();

        long id = ((Number) JsonPath.read(cuerpo, "$.id")).longValue();
        verify(cuentas).crearDelegado("ana", "ana@correo.co", id);
    }

    @Test
    void siKeycloakRechazaLaCuentaElEquipoNoQuedaInscrito() throws Exception {
        when(cuentas.crearDelegado(any(), any(), any()))
                .thenThrow(new ReglaDeNegocioException("Ya existe en Keycloak un usuario con ese correo"));
        String nombre = "Rechazado " + System.nanoTime();

        inscribir(nombre, "ana", "ana@correo.co")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe en Keycloak un usuario con ese correo"));

        assertThat(equipos.existsByNombreIgnoreCase(nombre)).isFalse();
    }

    @Test
    void correoInvalidoSeRechazaSinLlamarAKeycloak() throws Exception {
        inscribir("Correo malo " + System.nanoTime(), "ana", "no-es-un-correo")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.correoDelegado").exists());

        verify(cuentas, never()).crearDelegado(any(), any(), any());
    }

    private ResultActions inscribir(String nombre, String delegado, String correo) throws Exception {
        return mvc.perform(post("/api/equipos").with(MvcDePrueba.ORGANIZADOR)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"" + nombre + "\",\"delegado\":\"" + delegado
                        + "\",\"correoDelegado\":\"" + correo + "\"}"));
    }
}
