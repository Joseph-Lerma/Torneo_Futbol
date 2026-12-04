package co.edu.univalle.torneo.dto;

import java.time.LocalDateTime;
import co.edu.univalle.torneo.model.EstadoPartido;
import co.edu.univalle.torneo.model.Partido;

public record PartidoResponse(Long id, int jornada, Long localId, String local, Long visitanteId, String visitante,
                              LocalDateTime fechaHora, String escenario, EstadoPartido estado,
                              Integer golesLocal, Integer golesVisitante) {

    public static PartidoResponse de(Partido p) {
        return new PartidoResponse(p.getId(), p.getJornada(),
                p.getLocal().getId(), p.getLocal().getNombre(),
                p.getVisitante().getId(), p.getVisitante().getNombre(),
                p.getFechaHora(), p.getEscenario(), p.getEstado(),
                p.getGolesLocal(), p.getGolesVisitante());
    }
}
