package co.edu.univalle.torneo.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.univalle.torneo.dominio.ValidadorResultado;
import co.edu.univalle.torneo.dto.PartidoResponse;
import co.edu.univalle.torneo.dto.ResultadoRequest;
import co.edu.univalle.torneo.evento.PartidoFinalizado;
import co.edu.univalle.torneo.exception.RecursoNoEncontradoException;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import co.edu.univalle.torneo.model.EstadoPartido;
import co.edu.univalle.torneo.model.Gol;
import co.edu.univalle.torneo.model.Jugador;
import co.edu.univalle.torneo.model.Partido;
import co.edu.univalle.torneo.repository.GolRepository;
import co.edu.univalle.torneo.repository.JugadorRepository;
import co.edu.univalle.torneo.repository.PartidoRepository;

@Service
public class ResultadoService {

    private final PartidoRepository partidos;
    private final JugadorRepository jugadores;
    private final GolRepository goles;
    private final ApplicationEventPublisher eventos;

    public ResultadoService(PartidoRepository partidos, JugadorRepository jugadores, GolRepository goles,
                            ApplicationEventPublisher eventos) {
        this.partidos = partidos;
        this.jugadores = jugadores;
        this.goles = goles;
        this.eventos = eventos;
    }

    /** RF-06: guarda marcador y anotadores y deja el partido FINALIZADO, todo en una transacción. */
    @Transactional
    public PartidoResponse registrar(Long partidoId, ResultadoRequest req) {
        Partido p = buscar(partidoId);
        if (p.getEstado() == EstadoPartido.FINALIZADO) {
            throw new ReglaDeNegocioException("El partido ya tiene resultado");
        }
        return aplicar(p, req);
    }

    /**
     * RF-11: reemplaza el resultado de un partido finalizado. Sube la versión, así estadisticas-service
     * deshace el resultado anterior y aplica este, sin sumar el partido dos veces.
     */
    @Transactional
    public PartidoResponse corregir(Long partidoId, ResultadoRequest req) {
        Partido p = buscar(partidoId);
        if (p.getEstado() != EstadoPartido.FINALIZADO) {
            throw new ReglaDeNegocioException("El partido no tiene resultado para corregir");
        }
        goles.deleteByPartido(p);
        return aplicar(p, req);
    }

    private PartidoResponse aplicar(Partido p, ResultadoRequest req) {
        List<Jugador> anotadores = cargarAnotadores(req.anotadores());
        validar(p, req, anotadores);
        guardar(p, req, anotadores);
        return PartidoResponse.de(p);
    }

    private Partido buscar(Long partidoId) {
        return partidos.findById(partidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Partido " + partidoId + " no existe"));
    }

    /** Un Jugador por cada gol, en el mismo orden de la petición. */
    private List<Jugador> cargarAnotadores(List<Long> ids) {
        Map<Long, Jugador> porId = jugadores.findAllById(ids).stream()
                .collect(Collectors.toMap(Jugador::getId, Function.identity()));
        return ids.stream().map(id -> {
            Jugador j = porId.get(id);
            if (j == null) throw new RecursoNoEncontradoException("Jugador " + id + " no existe");
            return j;
        }).toList();
    }

    private void validar(Partido p, ResultadoRequest req, List<Jugador> anotadores) {
        ValidadorResultado.validar(p.getLocal().getId(), req.golesLocal(),
                p.getVisitante().getId(), req.golesVisitante(),
                anotadores.stream().map(j -> j.getEquipo().getId()).toList());
    }

    private void guardar(Partido p, ResultadoRequest req, List<Jugador> anotadores) {
        anotadores.forEach(j -> goles.save(new Gol(p, j)));
        p.setGolesLocal(req.golesLocal());
        p.setGolesVisitante(req.golesVisitante());
        p.setEstado(EstadoPartido.FINALIZADO);
        p.setVersion(p.getVersion() + 1);
        eventos.publishEvent(evento(p, anotadores));   // se envía a RabbitMQ después del commit
    }

    private PartidoFinalizado evento(Partido p, List<Jugador> anotadores) {
        List<PartidoFinalizado.Gol> lista = anotadores.stream()
                .map(j -> new PartidoFinalizado.Gol(j.getId(), j.getNombre(), j.getNumero(), j.getEquipo().getId()))
                .toList();
        return new PartidoFinalizado(p.getId(), p.getVersion(),
                p.getLocal().getId(), p.getLocal().getNombre(),
                p.getVisitante().getId(), p.getVisitante().getNombre(),
                p.getGolesLocal(), p.getGolesVisitante(), lista, Instant.now());
    }
}
