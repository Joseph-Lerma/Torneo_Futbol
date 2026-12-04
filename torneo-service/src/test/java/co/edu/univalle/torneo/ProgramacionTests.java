package co.edu.univalle.torneo;

import static co.edu.univalle.torneo.MvcDePrueba.ORGANIZADOR;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.model.EstadoPartido;
import co.edu.univalle.torneo.model.Partido;
import co.edu.univalle.torneo.repository.EquipoRepository;
import co.edu.univalle.torneo.repository.PartidoRepository;

/** HU-06: reprogramar cambia la fecha mientras no haya resultado; con resultado se rechaza. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class ProgramacionTests {

    @Autowired WebApplicationContext contexto;
    @Autowired EquipoRepository equipos;
    @Autowired PartidoRepository partidos;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MvcDePrueba.crear(contexto);
    }

    @Test
    void reprogramarUnPartidoSinResultadoCambiaLaFecha() throws Exception {
        Long id = partido(EstadoPartido.PROGRAMADO);
        programar(id, "2026-12-12T15:00:00").andExpect(status().isOk());
        programar(id, "2026-12-13T10:30:00")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fechaHora").value("2026-12-13T10:30:00"))
                .andExpect(jsonPath("$.escenario").value("Cancha 2"));
    }

    @Test
    void reprogramarUnPartidoFinalizadoSeRechaza() throws Exception {
        Long id = partido(EstadoPartido.FINALIZADO);
        programar(id, "2026-12-13T10:30:00")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No se puede reprogramar un partido que ya tiene resultado"));
    }

    private ResultActions programar(Long id, String fecha) throws Exception {
        return mvc.perform(put("/api/partidos/{id}/programacion", id).with(ORGANIZADOR)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fechaHora\":\"" + fecha + "\",\"escenario\":\"Cancha 2\"}"));
    }

    private Long partido(EstadoPartido estado) {
        Partido p = new Partido();
        p.setJornada(1);
        p.setLocal(equipo());
        p.setVisitante(equipo());
        p.setEstado(estado);
        return partidos.save(p).getId();
    }

    private Equipo equipo() {
        Equipo e = new Equipo();
        e.setNombre("Prog " + System.nanoTime());
        e.setDelegado("delegado");
        return equipos.save(e);
    }
}
