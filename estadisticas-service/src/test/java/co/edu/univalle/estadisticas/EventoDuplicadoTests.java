package co.edu.univalle.estadisticas;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import co.edu.univalle.estadisticas.evento.PartidoFinalizado;
import co.edu.univalle.estadisticas.repository.PartidoAplicadoRepository;
import co.edu.univalle.estadisticas.repository.PosicionEquipoRepository;

/** T-06: el mismo PartidoFinalizado enviado dos veces se suma una sola vez. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class EventoDuplicadoTests {

    @Autowired RabbitTemplate rabbit;
    @Autowired PosicionEquipoRepository posiciones;
    @Autowired PartidoAplicadoRepository aplicados;

    @Test
    void elMismoEventoDosVecesSeSumaUnaSolaVez() {
        PartidoFinalizado evento = evento(8801, 1, 8001L, 8002L);
        enviar(evento);
        enviar(evento);
        enviar(evento(8899, 1, 8003L, 8004L)); // la cola entrega en orden: cuando este llega, las dos copias ya pasaron

        await().atMost(Duration.ofSeconds(5)).until(() -> aplicados.findTopByPartidoIdOrderByVersionDesc(8899L).isPresent());
        assertThat(posiciones.findById(8001L).orElseThrow().aFila().jugados()).isEqualTo(1);
        assertThat(posiciones.findById(8002L).orElseThrow().aFila().puntos()).isZero();
    }

    @Test
    void otraVersionDelMismoPartidoNoSeTomaComoRepetida() {
        enviar(evento(8802, 1, 8005L, 8006L));
        enviar(evento(8802, 2, 8005L, 8006L));

        await().atMost(Duration.ofSeconds(5)).until(() -> aplicados.findTopByPartidoIdOrderByVersionDesc(8802L)
                .map(a -> a.getVersion() == 2).orElse(false));
    }

    private void enviar(PartidoFinalizado e) {
        rabbit.convertAndSend("torneo.eventos", "partido.finalizado", e);
    }

    private PartidoFinalizado evento(long partidoId, int version, Long localId, Long visitanteId) {
        return new PartidoFinalizado(partidoId, version, localId, "Local " + localId, visitanteId,
                "Visitante " + visitanteId, 1, 0,
                List.of(), Instant.parse("2026-12-03T20:00:00Z"));
    }
}
