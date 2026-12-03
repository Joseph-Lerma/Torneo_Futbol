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

/** Pruebas de integración del controlador de jugadores (RF-02): HTTP, servicio y PostgreSQL reales. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JugadorControllerTests {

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
    void mismoNumeroEnElMismoEquipoSeRechazaConElMensajeDelManejadorGlobal() throws Exception {
        long equipo = crearEquipo();

        inscribir(equipo, "Ana", 10)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numero").value(10))
                .andExpect(jsonPath("$.equipoId").value(Math.toIntExact(equipo)));

        inscribir(equipo, "Beto", 10)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El número 10 ya está en uso en este equipo"));
    }

    @Test
    void mismoNumeroEnOtroEquipoSeAcepta() throws Exception {
        long equipoA = crearEquipo();
        long equipoB = crearEquipo();

        inscribir(equipoA, "Caro", 7).andExpect(status().isCreated());
        inscribir(equipoB, "Dani", 7)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numero").value(7))
                .andExpect(jsonPath("$.equipoId").value(Math.toIntExact(equipoB)));
    }

    @Test
    void laPlantillaListaLosJugadoresDelEquipoOrdenadosPorNumero() throws Exception {
        long equipo = crearEquipo();
        inscribir(equipo, "Eva", 9).andExpect(status().isCreated());
        inscribir(equipo, "Fer", 3).andExpect(status().isCreated());

        mvc.perform(get("/api/equipos/{id}/jugadores", equipo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].numero").value(3))
                .andExpect(jsonPath("$[1].numero").value(9));
    }

    private long crearEquipo() throws Exception {
        String cuerpo = mvc.perform(post("/api/equipos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Equipo " + System.nanoTime() + "\",\"delegado\":\"delegado\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(cuerpo, "$.id")).longValue();
    }

    private ResultActions inscribir(long equipo, String nombre, int numero) throws Exception {
        String documento = "DOC-" + System.nanoTime();
        return mvc.perform(post("/api/equipos/{id}/jugadores", equipo)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"" + nombre + "\",\"documento\":\"" + documento + "\",\"numero\":" + numero + "}"));
    }
}
