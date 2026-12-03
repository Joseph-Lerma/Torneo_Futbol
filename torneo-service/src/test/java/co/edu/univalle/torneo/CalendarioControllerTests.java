package co.edu.univalle.torneo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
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

import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.model.EstadoPartido;
import co.edu.univalle.torneo.model.Jugador;
import co.edu.univalle.torneo.model.Partido;
import co.edu.univalle.torneo.repository.EquipoRepository;
import co.edu.univalle.torneo.repository.JugadorRepository;
import co.edu.univalle.torneo.repository.PartidoRepository;

/** Integración de POST /api/calendario/generar (RF-04 y final de RF-03). Todo se deshace al terminar. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class CalendarioControllerTests {

    @Autowired WebApplicationContext contexto;
    @Autowired EquipoRepository equipos;
    @Autowired JugadorRepository jugadores;
    @Autowired PartidoRepository partidos;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8)
                .build();
    }

    @Test
    void elSeptimoJugadorHabilitaAlEquipoYEntraAlCalendario() throws Exception {
        Equipo a = equipoCon(7);
        Equipo b = equipoCon(7);
        Equipo c = equipoCon(6);
        Equipo d = equipoCon(6);
        jugadores.save(jugador(c, 7));          // c llega a 7 y debe entrar; d se queda en 6

        int n = equipos.findHabilitados(7L).size();
        mvc.perform(post("/api/calendario/generar"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.partidos").value(n * (n - 1) / 2));

        List<Partido> lista = partidos.findAll();
        assertEquals(n * (n - 1) / 2, lista.size());
        assertTrue(lista.stream().anyMatch(p -> juega(p, c)), "el equipo con 7 entra");
        assertTrue(lista.stream().noneMatch(p -> juega(p, d)), "el equipo con 6 no entra");
        assertTrue(lista.stream().anyMatch(p -> juega(p, a) && juega(p, b)));

        Partido cualquiera = lista.get(0);                     // estado inicial que pide SCRUM-55
        assertEquals(EstadoPartido.PROGRAMADO, cualquiera.getEstado());
        assertNull(cualquiera.getFechaHora());
    }

    @Test
    void noDejaGenerarDosVeces() throws Exception {
        equipoCon(7);
        equipoCon(7);
        mvc.perform(post("/api/calendario/generar")).andExpect(status().isCreated());
        mvc.perform(post("/api/calendario/generar"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El calendario ya fue generado"));
    }

    private boolean juega(Partido p, Equipo e) {
        return p.getLocal().getId().equals(e.getId()) || p.getVisitante().getId().equals(e.getId());
    }

    private Equipo equipoCon(int cantidad) {
        Equipo e = new Equipo();
        e.setNombre("Cal " + System.nanoTime());
        e.setDelegado("delegado");
        e = equipos.save(e);
        for (int i = 1; i <= cantidad; i++) jugadores.save(jugador(e, i));
        return e;
    }

    private Jugador jugador(Equipo e, int numero) {
        Jugador j = new Jugador();
        j.setNombre("J" + numero);
        j.setDocumento("CAL-" + System.nanoTime());
        j.setNumero(numero);
        j.setEquipo(e);
        return j;
    }
}
