package co.edu.univalle.torneo;

import static co.edu.univalle.torneo.MvcDePrueba.ORGANIZADOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import co.edu.univalle.torneo.evento.PartidoFinalizado;
import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.model.EstadoPartido;
import co.edu.univalle.torneo.model.Jugador;
import co.edu.univalle.torneo.model.Partido;
import co.edu.univalle.torneo.repository.EquipoRepository;
import co.edu.univalle.torneo.repository.GolRepository;
import co.edu.univalle.torneo.repository.JugadorRepository;
import co.edu.univalle.torneo.repository.PartidoRepository;

/**
 * HU-07: un 3-1 con tres anotadores se rechaza; con cuatro se acepta y el partido queda finalizado.
 * HU-17: corregir reemplaza el resultado y los anotadores y sube la versión del evento.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@RecordApplicationEvents
class ResultadoControllerTests {

    @Autowired WebApplicationContext contexto;
    @Autowired EquipoRepository equipos;
    @Autowired JugadorRepository jugadores;
    @Autowired PartidoRepository partidos;
    @Autowired GolRepository goles;
    @Autowired ApplicationEvents eventos;
    MockMvc mvc;
    Partido partido;
    Long nueve, siete, diez;

    @BeforeEach
    void setUp() {
        mvc = MvcDePrueba.crear(contexto);
        Equipo local = equipo();
        Equipo visitante = equipo();
        nueve = jugador(local, 9);
        siete = jugador(local, 7);
        diez = jugador(visitante, 10);
        partido = new Partido();
        partido.setJornada(1);
        partido.setLocal(local);
        partido.setVisitante(visitante);
        partido = partidos.save(partido);
    }

    @Test
    void unTresAUnoConTresAnotadoresSeRechaza() throws Exception {
        registrar(3, 1, List.of(nueve, siete, diez))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El local marcó 3 goles y tiene 2 anotadores"));
        assertEquals(EstadoPartido.PROGRAMADO, partidos.findById(partido.getId()).orElseThrow().getEstado());
        assertEquals(0, eventos.stream(PartidoFinalizado.class).count());
    }

    @Test
    void conCuatroAnotadoresSeAceptaYElPartidoQuedaFinalizado() throws Exception {
        registrar(3, 1, List.of(nueve, nueve, siete, diez))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("FINALIZADO"))
                .andExpect(jsonPath("$.golesLocal").value(3))
                .andExpect(jsonPath("$.golesVisitante").value(1));

        assertEquals(4, goles.findAll().stream().filter(g -> g.getPartido().getId().equals(partido.getId())).count());
        PartidoFinalizado evento = eventos.stream(PartidoFinalizado.class).findFirst().orElseThrow();
        assertEquals(1, evento.version());
        assertEquals(4, evento.goles().size());
    }

    @Test
    void corregirUnDosACeroAUnoAUnoReemplazaElResultadoYSubeLaVersion() throws Exception {
        registrar(2, 0, List.of(nueve, siete)).andExpect(status().isOk());
        corregir(1, 1, List.of(nueve, diez))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.golesLocal").value(1))
                .andExpect(jsonPath("$.golesVisitante").value(1));

        assertEquals(2, goles.findAll().stream().filter(g -> g.getPartido().getId().equals(partido.getId())).count());
        PartidoFinalizado correccion = eventos.stream(PartidoFinalizado.class).reduce((a, b) -> b).orElseThrow();
        assertEquals(2, correccion.version());
        assertEquals(1, correccion.golesVisitante());
    }

    @Test
    void noSeCorrigeUnPartidoSinResultado() throws Exception {
        corregir(1, 0, List.of(nueve))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El partido no tiene resultado para corregir"));
    }

    private ResultActions registrar(int gl, int gv, List<Long> anotadores) throws Exception {
        return enviar(post("/api/partidos/{id}/resultado", partido.getId()), gl, gv, anotadores);
    }

    private ResultActions corregir(int gl, int gv, List<Long> anotadores) throws Exception {
        return enviar(put("/api/partidos/{id}/resultado", partido.getId()), gl, gv, anotadores);
    }

    private ResultActions enviar(MockHttpServletRequestBuilder peticion, int gl, int gv, List<Long> anotadores)
            throws Exception {
        String ids = anotadores.stream().map(String::valueOf).collect(Collectors.joining(","));
        return mvc.perform(peticion.with(ORGANIZADOR)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"golesLocal\":" + gl + ",\"golesVisitante\":" + gv + ",\"anotadores\":[" + ids + "]}"));
    }

    private Equipo equipo() {
        Equipo e = new Equipo();
        e.setNombre("Res " + System.nanoTime());
        e.setDelegado("delegado");
        return equipos.save(e);
    }

    private Long jugador(Equipo e, int numero) {
        Jugador j = new Jugador();
        j.setNombre("J" + numero);
        j.setDocumento("RES-" + System.nanoTime());
        j.setNumero(numero);
        j.setEquipo(e);
        return jugadores.save(j).getId();
    }
}
