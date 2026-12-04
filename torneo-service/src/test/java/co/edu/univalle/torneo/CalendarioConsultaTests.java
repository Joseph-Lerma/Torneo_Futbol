package co.edu.univalle.torneo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import co.edu.univalle.torneo.dominio.GeneradorCalendario;
import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.model.Partido;
import co.edu.univalle.torneo.repository.EquipoRepository;
import co.edu.univalle.torneo.repository.PartidoRepository;

/** HU-08: con los 28 partidos de 8 equipos, los filtros y la paginación de GET /api/partidos. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class CalendarioConsultaTests {

    @Autowired WebApplicationContext contexto;
    @Autowired EquipoRepository equipos;
    @Autowired PartidoRepository partidos;
    MockMvc mvc;
    List<Equipo> ocho = new ArrayList<>();

    @BeforeEach
    void cargar28Partidos() {
        mvc = MvcDePrueba.crear(contexto);
        for (int i = 0; i < 8; i++) {
            Equipo e = new Equipo();
            e.setNombre("Consulta " + i + " " + System.nanoTime());
            e.setDelegado("delegado");
            ocho.add(equipos.save(e));
        }
        for (var em : GeneradorCalendario.generar(ocho.stream().map(Equipo::getId).toList())) {
            Partido p = new Partido();
            p.setJornada(em.jornada());
            p.setLocal(equipos.getReferenceById(em.localId()));
            p.setVisitante(equipos.getReferenceById(em.visitanteId()));
            partidos.save(p);
        }
    }

    @Test
    void elFiltroPorEquipoDevuelveSusSietePartidos() throws Exception {
        mvc.perform(get("/api/partidos").param("equipoId", id(0)).param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.content.length()").value(7));
    }

    @Test
    void laPaginaRespetaElTamanoPedido() throws Exception {
        mvc.perform(get("/api/partidos").param("equipoId", id(3)).param("size", "5").param("page", "1"))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void losFiltrosSeCombinan() throws Exception {
        mvc.perform(get("/api/partidos").param("equipoId", id(5)).param("jornada", "4").param("estado", "PROGRAMADO"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].jornada").value(4));
    }

    private String id(int i) {
        return String.valueOf(ocho.get(i).getId());
    }
}
