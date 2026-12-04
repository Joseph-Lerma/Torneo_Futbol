package co.edu.univalle.torneo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

/** SCRUM-96: sin token o con un token inválido se responde 401; las consultas siguen siendo públicas. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SeguridadTests {

    @Autowired WebApplicationContext contexto;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MvcDePrueba.crear(contexto);
    }

    @Test
    void escribirSinTokenResponde401() throws Exception {
        mvc.perform(post("/api/equipos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Debe iniciar sesión"));
    }

    @Test
    void unTokenQueNoEsDeKeycloakResponde401() throws Exception {
        mvc.perform(post("/api/equipos").header("Authorization", "Bearer no-es-un-jwt")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void consultarNoPideToken() throws Exception {
        mvc.perform(get("/api/equipos/{id}", 999_999_999L)).andExpect(status().isNotFound());
    }

    @Test
    void elFrontendPuedeLlamarDesdeSuOrigen() throws Exception {
        mvc.perform(options("/api/equipos")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }
}