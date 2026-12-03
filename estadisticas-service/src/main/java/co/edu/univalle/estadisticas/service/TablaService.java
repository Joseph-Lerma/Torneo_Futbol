package co.edu.univalle.estadisticas.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import co.edu.univalle.estadisticas.evento.PartidoFinalizado;
import co.edu.univalle.estadisticas.model.PosicionEquipo;
import co.edu.univalle.estadisticas.repository.PosicionEquipoRepository;

@Service
public class TablaService {

    private final PosicionEquipoRepository posiciones;

    public TablaService(PosicionEquipoRepository posiciones) {
        this.posiciones = posiciones;
    }

    /** Suma el partido a las filas de los dos equipos, con las reglas de FilaTabla. */
    @Transactional
    public void aplicar(PartidoFinalizado e) {
        sumar(e.equipoLocalId(), e.equipoLocal(), e.golesLocal(), e.golesVisitante());
        sumar(e.equipoVisitanteId(), e.equipoVisitante(), e.golesVisitante(), e.golesLocal());
    }

    private void sumar(Long equipoId, String nombre, int hechos, int recibidos) {
        PosicionEquipo p = posiciones.findById(equipoId).orElseGet(() -> new PosicionEquipo(equipoId, nombre));
        p.actualizar(p.aFila().sumarPartido(hechos, recibidos));
        posiciones.save(p);
    }
}
