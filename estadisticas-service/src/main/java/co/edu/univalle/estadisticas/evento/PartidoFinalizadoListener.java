package co.edu.univalle.estadisticas.evento;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import co.edu.univalle.estadisticas.model.PartidoAplicado;
import co.edu.univalle.estadisticas.repository.PartidoAplicadoRepository;
import co.edu.univalle.estadisticas.service.TablaService;
import tools.jackson.databind.json.JsonMapper;

@Component
public class PartidoFinalizadoListener {

    private static final Logger log = LoggerFactory.getLogger(PartidoFinalizadoListener.class);

    private final TablaService tabla;
    private final PartidoAplicadoRepository aplicados;
    private final JsonMapper json;

    public PartidoFinalizadoListener(TablaService tabla, PartidoAplicadoRepository aplicados, JsonMapper json) {
        this.tabla = tabla;
        this.aplicados = aplicados;
        this.json = json;
    }

    /**
     * Consumo idempotente: la tabla y el registro del partido se guardan en la misma transacción.
     * Una versión nueva del mismo partido (corrección, HU-17) deshace primero la anterior.
     */
    @RabbitListener(queues = "${estadisticas.colas.partido-finalizado}")
    @Transactional
    public void alFinalizarPartido(PartidoFinalizado evento) {
        Optional<PartidoAplicado> anterior = aplicados.findTopByPartidoIdOrderByVersionDesc(evento.partidoId());
        if (anterior.isPresent() && anterior.get().getVersion() >= evento.version()) {
            log.info("PartidoFinalizado repetido o viejo, se descarta: partido {} versión {}",
                    evento.partidoId(), evento.version());
            return;
        }
        anterior.ifPresent(a -> tabla.revertir(json.readValue(a.getEvento(), PartidoFinalizado.class)));
        tabla.aplicar(evento);
        aplicados.save(new PartidoAplicado(evento.partidoId(), evento.version(), json.writeValueAsString(evento)));
    }
}
