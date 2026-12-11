package co.edu.univalle.torneo;

import static co.edu.univalle.torneo.MvcDePrueba.delegadoDe;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.model.Jugador;
import co.edu.univalle.torneo.repository.EquipoRepository;
import co.edu.univalle.torneo.repository.JugadorRepository;

/** HU-13: el equipo del delegado sale del token; cambiar el id en la petición no deja escribir en otro equipo. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class FronteraDelegadoTests {

    static final MockMultipartFile IMAGEN =
            new MockMultipartFile("archivo", "a.png", MediaType.IMAGE_PNG_VALUE, new byte[] {1, 2, 3});

    @Autowired WebApplicationContext contexto;
    @Autowired EquipoRepository equipos;
    @Autowired JugadorRepository jugadores;
    MockMvc mvc;
    Long suyo, ajeno;

    @BeforeEach
    void setUp() {
        mvc = MvcDePrueba.crear(contexto);
        suyo = equipo();
        ajeno = equipo();
    }

    @Test
    void inscribeEnSuEquipo() throws Exception {
        inscribir(suyo).andExpect(status().isCreated());
    }

    @Test
    void noInscribeEnOtroEquipoCambiandoElId() throws Exception {
        inscribir(ajeno).andExpect(status().isForbidden());
    }

    @Test
    void noSubeElEscudoDeOtroEquipo() throws Exception {
        mvc.perform(multipart("/api/equipos/{id}/escudo", ajeno).file(IMAGEN).with(delegadoDe(suyo)))
                .andExpect(status().isForbidden());
    }

    @Test
    void noSubeLaFotoDeUnJugadorDeOtroEquipo() throws Exception {
        Jugador j = new Jugador();
        j.setNombre("Ajeno");
        j.setDocumento("FRO-" + System.nanoTime());
        j.setNumero(4);
        j.setEquipo(equipos.getReferenceById(ajeno));
        Long id = jugadores.save(j).getId();
        mvc.perform(multipart("/api/jugadores/{id}/foto", id).file(IMAGEN).with(delegadoDe(suyo)))
                .andExpect(status().isForbidden());
    }

    private ResultActions inscribir(Long equipo) throws Exception {
        return mvc.perform(post("/api/equipos/{id}/jugadores", equipo).with(delegadoDe(suyo))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Ana\",\"documento\":\"FRO-" + System.nanoTime() + "\",\"numero\":5}"));
    }

    private Long equipo() {
        Equipo e = new Equipo();
        e.setNombre("Frontera " + System.nanoTime());
        e.setDelegado("delegado");
        return equipos.save(e).getId();
    }
}
