package co.edu.univalle.estadisticas.service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.univalle.estadisticas.dominio.CalculadoraTabla;
import co.edu.univalle.estadisticas.dto.FilaTablaResponse;
import co.edu.univalle.estadisticas.dto.GoleadorResponse;
import co.edu.univalle.estadisticas.evento.PartidoFinalizado;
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

    /** Suma el partido a las filas de los dos equipos (reglas de FilaTabla) y un gol a cada anotador. */
    @Transactional
    public void aplicar(PartidoFinalizado e) {
        sumar(e.equipoLocalId(), e.equipoLocal(), e.golesLocal(), e.golesVisitante());
        sumar(e.equipoVisitanteId(), e.equipoVisitante(), e.golesVisitante(), e.golesLocal());
        e.goles().forEach(g -> sumarGol(e, g));
    }

    private void sumar(Long equipoId, String nombre, int hechos, int recibidos) {
        PosicionEquipo p = posiciones.findById(equipoId).orElseGet(() -> new PosicionEquipo(equipoId, nombre));
        p.actualizar(p.aFila().sumarPartido(hechos, recibidos));
        posiciones.save(p);
    }

    private void sumarGol(PartidoFinalizado e, PartidoFinalizado.Gol g) {
        String equipo = g.equipoId().equals(e.equipoLocalId()) ? e.equipoLocal() : e.equipoVisitante();
        Goleador goleador = goleadores.findById(g.jugadorId())
                .orElseGet(() -> new Goleador(g.jugadorId(), g.nombre(), g.numero(), g.equipoId(), equipo));
        goleador.sumarGol();
        goleadores.save(goleador);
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
}
