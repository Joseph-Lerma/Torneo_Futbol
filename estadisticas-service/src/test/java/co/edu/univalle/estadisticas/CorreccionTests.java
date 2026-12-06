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

import co.edu.univalle.estadisticas.dominio.FilaTabla;
import co.edu.univalle.estadisticas.evento.PartidoFinalizado;
import co.edu.univalle.estadisticas.evento.PartidoFinalizado.Gol;
import co.edu.univalle.estadisticas.repository.GoleadorRepository;
import co.edu.univalle.estadisticas.repository.PartidoAplicadoRepository;
import co.edu.univalle.estadisticas.repository.PosicionEquipoRepository;

/** HU-17: un 2-0 corregido a 1-1 deja la tabla como si solo se hubiera jugado el 1-1. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CorreccionTests {

    static final Gol ANA = new Gol(8701L, "Ana", 9, 8601L), BEA = new Gol(8702L, "Bea", 7, 8601L),
            CARO = new Gol(8703L, "Caro", 10, 8602L);

    @Autowired RabbitTemplate rabbit;
    @Autowired PosicionEquipoRepository posiciones;
    @Autowired GoleadorRepository goleadores;
    @Autowired PartidoAplicadoRepository aplicados;

    @Test
    void elResultadoCorregidoReemplazaAlAnterior() {
        enviar(evento(1, 2, 0, List.of(ANA, BEA)));
        enviar(evento(2, 1, 1, List.of(ANA, CARO)));
        enviar(evento(1, 2, 0, List.of(ANA, BEA)));   // la versión vieja repetida no vuelve a contar
        enviar(new PartidoFinalizado(8699L, 1, 8698L, "Marca A", 8699L, "Marca B", 0, 0, List.of(), Instant.now()));

        await().atMost(Duration.ofSeconds(5)).until(() -> aplicados.findTopByPartidoIdOrderByVersionDesc(8699L).isPresent());
        assertThat(fila(8601L)).isEqualTo(new FilaTabla("Corrección A", 1, 0, 1, 0, 1, 1));
        assertThat(fila(8602L)).isEqualTo(new FilaTabla("Corrección B", 1, 0, 1, 0, 1, 1));
        assertThat(goleadores.findById(8701L).orElseThrow().getGoles()).isEqualTo(1);
        assertThat(goleadores.findById(8702L)).isEmpty();
        assertThat(goleadores.findById(8703L).orElseThrow().getGoles()).isEqualTo(1);
    }

    private FilaTabla fila(Long equipoId) {
        return posiciones.findById(equipoId).orElseThrow().aFila();
    }

    private void enviar(PartidoFinalizado e) {
        rabbit.convertAndSend("torneo.eventos", "partido.finalizado", e);
    }

    private PartidoFinalizado evento(int version, int gl, int gv, List<Gol> goles) {
        return new PartidoFinalizado(8600L, version, 8601L, "Corrección A", 8602L, "Corrección B", gl, gv, goles,
                Instant.parse("2026-12-08T20:00:00Z"));
    }
}
