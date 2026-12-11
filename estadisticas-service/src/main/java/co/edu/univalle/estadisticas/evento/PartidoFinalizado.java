package co.edu.univalle.estadisticas.evento;

import java.time.Instant;
import java.util.List;

/**
 * Evento que torneo-service publica cuando un partido termina o se corrige su resultado.
 * Contrato JSON compartido entre los dos servicios: si se cambia en uno, hay que cambiarlo en el otro.
 * La versión sube con cada corrección (HU-17), así un evento repetido se reconoce por (partidoId, version).
 */
public record PartidoFinalizado(
        Long partidoId,
        int version,
        Long equipoLocalId,
        String equipoLocal,
        Long equipoVisitanteId,
        String equipoVisitante,
        int golesLocal,
        int golesVisitante,
        List<Gol> goles,
        Instant finalizadoEn) {

    /** Un gol: quién lo hizo y para qué equipo. */
    public record Gol(Long jugadorId, String nombre, int numero, Long equipoId) {}
}
