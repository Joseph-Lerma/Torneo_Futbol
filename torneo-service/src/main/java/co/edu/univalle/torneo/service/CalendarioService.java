package co.edu.univalle.torneo.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import co.edu.univalle.torneo.dominio.GeneradorCalendario;
import co.edu.univalle.torneo.dominio.ReglasHabilitacion;
import co.edu.univalle.torneo.dto.CalendarioResumen;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.model.Partido;
import co.edu.univalle.torneo.repository.EquipoRepository;
import co.edu.univalle.torneo.repository.PartidoRepository;

@Service
public class CalendarioService {

    private final PartidoRepository partidos;
    private final EquipoRepository equipos;

    public CalendarioService(PartidoRepository partidos, EquipoRepository equipos) {
        this.partidos = partidos;
        this.equipos = equipos;
    }

    @Transactional
    public CalendarioResumen generar() {
        if (partidos.count() > 0) {
            throw new ReglaDeNegocioException("El calendario ya fue generado");
        }
        // RF-03: solo entran los equipos con 7 o más jugadores
        List<Equipo> habilitados = equipos.findHabilitados(ReglasHabilitacion.MINIMO_JUGADORES);
        if (habilitados.size() < 2) {
            throw new ReglaDeNegocioException("Se necesitan al menos 2 equipos habilitados");
        }
        Map<Long, Equipo> porId = new LinkedHashMap<>();
        habilitados.forEach(e -> porId.put(e.getId(), e));

        List<GeneradorCalendario.Emparejamiento> lista =
                GeneradorCalendario.generar(new ArrayList<>(porId.keySet()));
        for (GeneradorCalendario.Emparejamiento em : lista) {
            Partido p = new Partido();
            p.setJornada(em.jornada());
            p.setLocal(porId.get(em.localId()));
            p.setVisitante(porId.get(em.visitanteId()));
            partidos.save(p);                       // queda PROGRAMADO y sin fecha
        }
        int jornadas = lista.stream().mapToInt(GeneradorCalendario.Emparejamiento::jornada).max().orElse(0);
        return new CalendarioResumen(jornadas, lista.size());
    }
}
