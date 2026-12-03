package co.edu.univalle.estadisticas.evento;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import co.edu.univalle.estadisticas.service.TablaService;

@Component
public class PartidoFinalizadoListener {

    private final TablaService tabla;

    public PartidoFinalizadoListener(TablaService tabla) {
        this.tabla = tabla;
    }

    @RabbitListener(queues = "${estadisticas.colas.partido-finalizado}")
    public void alFinalizarPartido(PartidoFinalizado evento) {
        tabla.aplicar(evento);
    }
}
