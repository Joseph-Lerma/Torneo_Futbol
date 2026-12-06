package co.edu.univalle.torneo;

import static co.edu.univalle.torneo.MvcDePrueba.delegadoDe;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.repository.EquipoRepository;

/** SCRUM-97: un token válido con el rol equivocado recibe 403 (matriz de autorización del RQ-03). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class SeguridadPorRolTests {

    @Autowired WebApplicationContext contexto;
    @Autowired EquipoRepository equipos;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MvcDePrueba.crear(contexto);
    }

    @Test
    void elDelegadoNoInscribeEquipos() throws Exception {
        mvc.perform(post("/api/equipos").with(delegadoDe(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Rol " + System.nanoTime() + "\",\"delegado\":\"d\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("No tiene permiso para esta operación"));
    }

    @Test
    void elDelegadoNoGeneraElCalendario() throws Exception {
        mvc.perform(post("/api/calendario/generar").with(delegadoDe(1L)))
                .andExpect(status().isForbidden());
    }

    @Test
    void elDelegadoSiInscribeJugadoresEnSuEquipo() throws Exception {
        Long suEquipo = equipo();
        mvc.perform(post("/api/equipos/{id}/jugadores", suEquipo).with(delegadoDe(suEquipo))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"documento\":\"ROL-" + System.nanoTime() + "\",\"numero\":5}"))
                .andExpect(status().isCreated());
    }

    @Test
    void unTokenSinRolesNoInscribeJugadores() throws Exception {
        mvc.perform(post("/api/equipos/{id}/jugadores", equipo()).with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"documento\":\"ROL-" + System.nanoTime() + "\",\"numero\":5}"))
                .andExpect(status().isForbidden());
    }

    private Long equipo() {
        Equipo e = new Equipo();
        e.setNombre("Rol " + System.nanoTime());
        e.setDelegado("delegado");
        return equipos.save(e).getId();
    }
}
