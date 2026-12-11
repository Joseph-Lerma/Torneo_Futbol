package co.edu.univalle.estadisticas.service;

import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import co.edu.univalle.estadisticas.dominio.CalculadoraTabla;
import co.edu.univalle.estadisticas.dominio.FilaTabla;
import co.edu.univalle.estadisticas.dto.FilaTablaResponse;
import co.edu.univalle.estadisticas.dto.GoleadorResponse;
import co.edu.univalle.estadisticas.evento.PartidoFinalizado;
import co.edu.univalle.estadisticas.exception.RecursoNoEncontradoException;
import co.edu.univalle.estadisticas.model.Goleador;
import co.edu.univalle.estadisticas.model.PosicionEquipo;
import co.edu.univalle.estadisticas.repository.GoleadorRepository;
import co.edu.univalle.estadisticas.repository.PosicionEquipoRepository;

@Service
public class TablaService {

    private final PosicionEquipoRepository posiciones;
    private final GoleadorRepository goleadores;

    public TablaService(PosicionEquipoRepository posiciones, GoleadorRepository goleadores) {
        this.posiciones = posiciones;
        this.goleadores = goleadores;
    }

    /** Una operación sobre la fila de un equipo: sumar o quitar un partido. */
    private interface CambioFila {
        FilaTabla aplicar(FilaTabla fila, int golesHechos, int golesRecibidos);
    }

    /** Suma el partido a las filas de los dos equipos (reglas de FilaTabla) y un gol a cada anotador. */
    @Transactional
    public void aplicar(PartidoFinalizado e) {
        cambiar(e, FilaTabla::sumarPartido, Goleador::sumarGol);
    }

    /** Deshace un partido ya aplicado, antes de aplicar su resultado corregido (HU-17). */
    @Transactional
    public void revertir(PartidoFinalizado e) {
        cambiar(e, FilaTabla::quitarPartido, Goleador::quitarGol);
    }

    private void cambiar(PartidoFinalizado e, CambioFila fila, Consumer<Goleador> gol) {
        cambiarFila(e.equipoLocalId(), e.equipoLocal(), fila, e.golesLocal(), e.golesVisitante());
        cambiarFila(e.equipoVisitanteId(), e.equipoVisitante(), fila, e.golesVisitante(), e.golesLocal());
        e.goles().forEach(g -> cambiarGoleador(e, g, gol));
    }

    private void cambiarFila(Long equipoId, String nombre, CambioFila cambio, int hechos, int recibidos) {
        PosicionEquipo p = posiciones.findById(equipoId).orElseGet(() -> new PosicionEquipo(equipoId, nombre));
        p.actualizar(cambio.aplicar(p.aFila(), hechos, recibidos));
        posiciones.save(p);
    }

    private void cambiarGoleador(PartidoFinalizado e, PartidoFinalizado.Gol g, Consumer<Goleador> cambio) {
        String equipo = g.equipoId().equals(e.equipoLocalId()) ? e.equipoLocal() : e.equipoVisitante();
        Goleador goleador = goleadores.findById(g.jugadorId())
                .orElseGet(() -> new Goleador(g.jugadorId(), g.nombre(), g.numero(), g.equipoId(), equipo));
        cambio.accept(goleador);
        if (goleador.getGoles() == 0) {
            goleadores.delete(goleador);       // quien se quedó sin goles sale de la tabla
        } else {
            goleadores.save(goleador);
        }
    }

    /** La tabla guardada, ordenada con los mismos criterios de desempate de CalculadoraTabla. */
    @Transactional(readOnly = true)
    public List<FilaTablaResponse> tabla() {
        List<PosicionEquipo> filas = posiciones.findAll().stream()
                .sorted(Comparator.comparing(PosicionEquipo::aFila, CalculadoraTabla.ORDEN_TABLA))
                .toList();
        return IntStream.range(0, filas.size()).mapToObj(i -> FilaTablaResponse.de(i + 1, filas.get(i))).toList();
    }

    /** Goleadores de mayor a menor; con los mismos goles, por nombre. */
    @Transactional(readOnly = true)
    public List<GoleadorResponse> goleadores() {
        List<Goleador> lista = goleadores.findAllByOrderByGolesDescNombreAsc();
        return IntStream.range(0, lista.size()).mapToObj(i -> GoleadorResponse.de(i + 1, lista.get(i))).toList();
    }

    /** La fila de un equipo con su posición (T-07: la pide torneo-service por HTTP). */
    @Transactional(readOnly = true)
    public FilaTablaResponse fila(Long equipoId) {
        return tabla().stream()
                .filter(f -> f.equipoId().equals(equipoId))
                .findFirst()
                .orElseThrow(() -> new RecursoNoEncontradoException("El equipo " + equipoId + " no tiene partidos jugados"));
    }
}

