package co.edu.univalle.torneo;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.AnonymousQueue;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.transaction.support.TransactionTemplate;

import co.edu.univalle.torneo.evento.PartidoFinalizado;

/** HU-09: el PartidoFinalizado sale a RabbitMQ cuando la transacción del resultado se confirma, y no antes. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PublicadorEventosTests {

    @Autowired ApplicationEventPublisher eventos;
    @Autowired TransactionTemplate transaccion;
    @Autowired RabbitTemplate rabbitTemplate;
    @Autowired AmqpAdmin amqpAdmin;
    @Autowired TopicExchange torneoEventosExchange;
    Queue cola;

    @BeforeEach
    void escucharComoEstadisticas() {
        // Cola temporal que escucha lo mismo que escucha estadisticas-service
        cola = new AnonymousQueue();
        amqpAdmin.declareQueue(cola);
        amqpAdmin.declareBinding(BindingBuilder.bind(cola).to(torneoEventosExchange).with("partido.finalizado"));
    }

    @Test
    void alConfirmarseLaTransaccionElEventoLlegaAlExchange() {
        PartidoFinalizado enviado = evento();
        transaccion.executeWithoutResult(t -> eventos.publishEvent(enviado));

        assertThat(recibir(5_000)).isEqualTo(enviado);
    }

    @Test
    void siLaTransaccionSeDeshaceNoSePublicaNada() {
        transaccion.executeWithoutResult(t -> {
            eventos.publishEvent(evento());
            t.setRollbackOnly();
        });

        assertThat(recibir(1_000)).isNull();
    }

    private PartidoFinalizado recibir(long esperaMs) {
        return rabbitTemplate.receiveAndConvert(cola.getName(), esperaMs,
                new ParameterizedTypeReference<PartidoFinalizado>() { });
    }

    private PartidoFinalizado evento() {
        return new PartidoFinalizado(
                1L, 1, 10L, "Visca Barça", 20L, "Real Univalle", 2, 1,
                List.of(new PartidoFinalizado.Gol(100L, "Ana", 9, 10L),
                        new PartidoFinalizado.Gol(101L, "Bea", 7, 10L),
                        new PartidoFinalizado.Gol(200L, "Caro", 10, 20L)),
                Instant.parse("2026-11-15T20:00:00Z"));
    }
}
