package co.edu.univalle.torneo;

import static co.edu.univalle.torneo.MvcDePrueba.delegadoDe;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

/** SCRUM-99: los intentos rechazados quedan en el log con usuario, operación y recurso. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class RegistroRechazosTests {

    @Autowired WebApplicationContext contexto;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MvcDePrueba.crear(contexto);
    }

    @Test
    void unRechazoPorRolQuedaRegistrado(CapturedOutput salida) throws Exception {
        mvc.perform(post("/api/calendario/generar").with(delegadoDe(1L))).andExpect(status().isForbidden());
        assertThat(salida.getOut())
                .contains("Acceso rechazado 403 usuario=user operacion=POST recurso=/api/calendario/generar");
    }

    @Test
    void unaPeticionSinTokenQuedaRegistrada(CapturedOutput salida) throws Exception {
        mvc.perform(post("/api/calendario/generar")).andExpect(status().isUnauthorized());
        assertThat(salida.getOut())
                .contains("Acceso rechazado 401 usuario=anonimo operacion=POST recurso=/api/calendario/generar");
    }
}
