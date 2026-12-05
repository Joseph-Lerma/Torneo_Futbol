package co.edu.univalle.estadisticas;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import co.edu.univalle.estadisticas.evento.PartidoFinalizado;
import co.edu.univalle.estadisticas.evento.PartidoFinalizado.Gol;
import co.edu.univalle.estadisticas.repository.GoleadorRepository;
import co.edu.univalle.estadisticas.repository.PosicionEquipoRepository;
import co.edu.univalle.estadisticas.service.TablaService;

/** HU-11: tres partidos entre tres equipos; la suma de goles de los goleadores cuadra con los GF. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class GoleadoresTests {

    static final Set<Long> EQUIPOS = Set.of(9001L, 9002L, 9003L);
    static final Gol ANA = new Gol(9101L, "Ana", 9, 9001L), BEA = new Gol(9102L, "Bea", 7, 9001L),
            CARO = new Gol(9201L, "Caro", 10, 9002L), DANI = new Gol(9301L, "Dani", 11, 9003L);

    @Autowired TablaService tabla;
    @Autowired GoleadorRepository goleadores;
    @Autowired PosicionEquipoRepository posiciones;
    @Autowired WebApplicationContext contexto;

    @BeforeEach
    void tresPartidos() {
        tabla.aplicar(partido(9901, 9001L, 9002L, 2, 1, List.of(ANA, ANA, CARO)));
        tabla.aplicar(partido(9902, 9002L, 9003L, 0, 0, List.of()));
        tabla.aplicar(partido(9903, 9003L, 9001L, 1, 2, List.of(DANI, ANA, BEA)));
    }

    @Test
    void laSumaDeGolesDeLosGoleadoresEsIgualALosGolesAFavor() {
        int goles = goleadores.findAll().stream()
                .filter(g -> EQUIPOS.contains(g.getEquipoId())).mapToInt(g -> g.getGoles()).sum();
        int golesAFavor = posiciones.findAllById(EQUIPOS).stream()
                .mapToInt(p -> p.aFila().golesAFavor()).sum();
        assertThat(goles).isEqualTo(6).isEqualTo(golesAFavor);
    }

    @Test
    void laConsultaListaDeMayorAMenorConEquipoYNumero() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8).build();
        mvc.perform(get("/api/goleadores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.jugadorId >= 9101 && @.jugadorId <= 9301)].nombre")
                        .value(contains("Ana", "Bea", "Caro", "Dani")))
                .andExpect(jsonPath("$[?(@.nombre == 'Ana' && @.jugadorId == 9101)].goles").value(contains(3)))
                .andExpect(jsonPath("$[?(@.jugadorId == 9101)].equipo").value(contains("Equipo 9001")))
                .andExpect(jsonPath("$[?(@.jugadorId == 9101)].numero").value(contains(9)));
    }

    private PartidoFinalizado partido(long id, Long local, Long visitante, int gl, int gv, List<Gol> goles) {
        return new PartidoFinalizado(id, 1, local, "Equipo " + local, visitante, "Equipo " + visitante,
                gl, gv, goles, Instant.parse("2026-12-06T20:00:00Z"));
    }
}
