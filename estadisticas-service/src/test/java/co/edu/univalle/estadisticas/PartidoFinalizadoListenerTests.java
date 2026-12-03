package co.edu.univalle.estadisticas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import co.edu.univalle.estadisticas.repository.PosicionEquipoRepository;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PartidoFinalizadoListenerTests {

    @Autowired RabbitTemplate rabbitTemplate;
    @Autowired PosicionEquipoRepository posiciones;

    @Test
    void elEventoQuePublicaTorneoServiceActualizaLaTabla() {
        // Mismo JSON y mismo __TypeId__ (clase de OTRO paquete) que pone torneo-service al publicar
        String json = """
                {"partidoId":5001,"version":1,"equipoLocalId":5001,"equipoLocal":"Visca Barça",
                 "equipoVisitanteId":5002,"equipoVisitante":"Real Univalle","golesLocal":2,"golesVisitante":1,
                 "goles":[{"jugadorId":1,"nombre":"Ana","numero":9,"equipoId":5001},
                          {"jugadorId":2,"nombre":"Bea","numero":7,"equipoId":5001},
                          {"jugadorId":3,"nombre":"Caro","numero":10,"equipoId":5002}],
                 "finalizadoEn":"2026-11-15T20:00:00Z"}""";
        Message mensaje = MessageBuilder.withBody(json.getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setHeader("__TypeId__", "co.edu.univalle.torneo.evento.PartidoFinalizado")
                .build();

        rabbitTemplate.send("torneo.eventos", "partido.finalizado", mensaje);

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            assertThat(posiciones.findById(5001L)).get().extracting(p -> p.aFila().puntos()).isEqualTo(3);
            assertThat(posiciones.findById(5002L)).get().extracting(p -> p.aFila().perdidos()).isEqualTo(1);
        });
    }
}
