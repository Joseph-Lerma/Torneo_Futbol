package co.edu.univalle.estadisticas;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import co.edu.univalle.estadisticas.evento.PartidoFinalizado;
import co.edu.univalle.estadisticas.repository.PartidoAplicadoRepository;

/** T-12: la versión que recalcula en cada consulta da la misma tabla que la materializada, también tras una corrección. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ContrasteTests {

    @Autowired RabbitTemplate rabbit;
    @Autowired PartidoAplicadoRepository aplicados;
    @Autowired WebApplicationContext contexto;

    @Test
    void lasDosVersionesDanLaMismaTabla() throws Exception {
        enviar(8501L, 1, 8511L, 8512L, 3, 0);
        enviar(8502L, 1, 8512L, 8513L, 1, 1);
        enviar(8502L, 2, 8512L, 8513L, 0, 2);   // corrección: la contraste solo cuenta la última versión
        await().atMost(Duration.ofSeconds(5)).until(() -> aplicados.findTopByPartidoIdOrderByVersionDesc(8502L)
                .map(a -> a.getVersion() == 2).orElse(false));

        MockMvc mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8).build();
        for (String url : List.of("/api/tabla", "/api/tabla/contraste")) {
            mvc.perform(get(url))
                    .andExpect(jsonPath("$[?(@.equipo =~ /Contraste.*/)].equipo")
                            .value(contains("Contraste 8511", "Contraste 8513", "Contraste 8512")))
                    .andExpect(jsonPath("$[?(@.equipo =~ /Contraste.*/)].puntos").value(contains(3, 3, 0)))
                    .andExpect(jsonPath("$[?(@.equipo == 'Contraste 8513')].equipoId").value(contains(8513)));
        }
    }

    private void enviar(Long partido, int version, Long local, Long visitante, int gl, int gv) {
        rabbit.convertAndSend("torneo.eventos", "partido.finalizado", new PartidoFinalizado(partido, version,
                local, "Contraste " + local, visitante, "Contraste " + visitante, gl, gv, List.of(),
                Instant.parse("2026-12-09T20:00:00Z")));
    }
}
