package co.edu.univalle.estadisticas.evento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import co.edu.univalle.estadisticas.model.PartidoAplicado;
import co.edu.univalle.estadisticas.repository.PartidoAplicadoRepository;
import co.edu.univalle.estadisticas.service.TablaService;

@Component
public class PartidoFinalizadoListener {

    private static final Logger log = LoggerFactory.getLogger(PartidoFinalizadoListener.class);

    private final TablaService tabla;
    private final PartidoAplicadoRepository aplicados;

    public PartidoFinalizadoListener(TablaService tabla, PartidoAplicadoRepository aplicados) {
        this.tabla = tabla;
        this.aplicados = aplicados;
    }

    /** Consumo idempotente: la tabla y el registro del partido se guardan en la misma transacción. */
    @RabbitListener(queues = "${estadisticas.colas.partido-finalizado}")
    @Transactional
    public void alFinalizarPartido(PartidoFinalizado evento) {
        if (aplicados.existsByPartidoIdAndVersion(evento.partidoId(), evento.version())) {
            log.info("PartidoFinalizado repetido, se descarta: partido {} versión {}", evento.partidoId(), evento.version());
            return;
        }
        tabla.aplicar(evento);
        aplicados.save(new PartidoAplicado(evento.partidoId(), evento.version()));
    }
}
