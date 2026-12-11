package co.edu.univalle.estadisticas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import co.edu.univalle.estadisticas.dominio.FilaTabla;
import co.edu.univalle.estadisticas.evento.PartidoFinalizado;
import co.edu.univalle.estadisticas.repository.PosicionEquipoRepository;
import co.edu.univalle.estadisticas.service.TablaService;

/** Tabla materializada (HU-10): cada prueba parte de la misma jornada y se deshace al terminar. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class TablaTests {

    @Autowired TablaService tabla;
    @Autowired PosicionEquipoRepository posiciones;
    @Autowired WebApplicationContext contexto;

    @BeforeEach
    void sembrarJornada() {
        tabla.aplicar(partido(7001, 7001L, "Jornada A", 7002L, "Jornada B", 2, 0));
        tabla.aplicar(partido(7002, 7003L, "Jornada C", 7004L, "Jornada D", 3, 1));
    }

    @Test
    void cadaPartidoQuedaSumadoEnLaFilaDeSusEquipos() {
        assertThat(fila(7001L)).isEqualTo(new FilaTabla("Jornada A", 1, 1, 0, 0, 2, 0));
        assertThat(fila(7002L)).isEqualTo(new FilaTabla("Jornada B", 1, 0, 0, 1, 0, 2));
        assertThat(fila(7003L)).isEqualTo(new FilaTabla("Jornada C", 1, 1, 0, 0, 3, 1));
        assertThat(fila(7004L)).isEqualTo(new FilaTabla("Jornada D", 1, 0, 0, 1, 1, 3));
    }

    @Test
    void laConsultaDevuelveLaTablaOrdenadaPorPuntosDiferenciaYGoles() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8).build();
        // C y A empatan en puntos y diferencia: gana C por goles a favor; igual D sobre B
        mvc.perform(get("/api/tabla"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.equipo =~ /Jornada.*/)].equipo")
                        .value(contains("Jornada C", "Jornada A", "Jornada D", "Jornada B")))
                .andExpect(jsonPath("$[?(@.equipo == 'Jornada C')].puntos").value(contains(3)))
                .andExpect(jsonPath("$[?(@.equipo == 'Jornada C')].diferenciaGoles").value(contains(2)));
    }

    @Test
    void laFilaDeUnEquipoTraeSuPosicion() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8).build();
        mvc.perform(get("/api/tabla/{id}", 7003L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipo").value("Jornada C"))
                .andExpect(jsonPath("$.puntos").value(3));
        mvc.perform(get("/api/tabla/{id}", 7999L)).andExpect(status().isNotFound());
    }

    private FilaTabla fila(Long equipoId) {
        return posiciones.findById(equipoId).orElseThrow().aFila();
    }

    static PartidoFinalizado partido(long id, Long localId, String local, Long visitanteId, String visitante,
                                     int gl, int gv) {
        return new PartidoFinalizado(id, 1, localId, local, visitanteId, visitante, gl, gv,
                List.of(), Instant.parse("2026-12-03T20:00:00Z"));
    }
}
