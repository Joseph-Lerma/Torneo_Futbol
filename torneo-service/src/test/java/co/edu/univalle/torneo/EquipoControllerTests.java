package co.edu.univalle.torneo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

/** Pruebas de integración del controlador de equipos (RF-01): HTTP, servicio y PostgreSQL reales. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class EquipoControllerTests {

    @Autowired
    WebApplicationContext contexto;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8)
                .build();
    }

    @Test
    void creaYConsultaUnEquipo() throws Exception {
        String nombre = "Equipo " + System.nanoTime();

        String cuerpo = crear(nombre, "delegado")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value(nombre))
                .andExpect(jsonPath("$.tieneEscudo").value(false))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(cuerpo, "$.id")).longValue();

        mvc.perform(get("/api/equipos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value(nombre))
                .andExpect(jsonPath("$.delegado").value("delegado"));
    }

    @Test
    void nombreRepetidoSeRechazaConElMensajeDelManejadorGlobal() throws Exception {
        String nombre = "Repetido " + System.nanoTime();
        crear(nombre, "delegado").andExpect(status().isCreated());

        String mismoNombreEnMayusculas = nombre.toUpperCase();
        crear(mismoNombreEnMayusculas, "otro")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un equipo llamado " + mismoNombreEnMayusculas));
    }

    @Test
    void equipoQueNoExisteDevuelve404() throws Exception {
        mvc.perform(get("/api/equipos/{id}", 999_999_999L))
                .andExpect(status().isNotFound());
    }

    private ResultActions crear(String nombre, String delegado) throws Exception {
        return mvc.perform(post("/api/equipos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"" + nombre + "\",\"delegado\":\"" + delegado + "\"}"));
    }
}
