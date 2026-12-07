package co.edu.univalle.estadisticas.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.univalle.estadisticas.dominio.CalculadoraTabla;
import co.edu.univalle.estadisticas.dominio.FilaTabla;
import co.edu.univalle.estadisticas.dominio.ResultadoPartido;
import co.edu.univalle.estadisticas.dto.FilaTablaResponse;
import co.edu.univalle.estadisticas.evento.PartidoFinalizado;
import co.edu.univalle.estadisticas.repository.PartidoAplicadoRepository;
import tools.jackson.databind.json.JsonMapper;

/**
 * T-12: versión de contraste que recalcula la tabla recorriendo todos los partidos en cada consulta.
 * Solo existe para compararla con la tabla materializada en la prueba de carga (RQ-01).
 */
@Service
public class TablaContrasteService {

    private final PartidoAplicadoRepository aplicados;
    private final JsonMapper json;
    private final CalculadoraTabla calculadora = new CalculadoraTabla();

    public TablaContrasteService(PartidoAplicadoRepository aplicados, JsonMapper json) {
        this.aplicados = aplicados;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public List<FilaTablaResponse> tabla() {
        List<PartidoFinalizado> partidos = aplicados.findUltimasVersiones().stream()
                .map(a -> json.readValue(a.getEvento(), PartidoFinalizado.class))
                .toList();
        Map<String, Long> idPorEquipo = new HashMap<>();
        partidos.forEach(p -> {
            idPorEquipo.put(p.equipoLocal(), p.equipoLocalId());
            idPorEquipo.put(p.equipoVisitante(), p.equipoVisitanteId());
        });
        List<FilaTabla> filas = calculadora.calcular(partidos.stream()
                .map(p -> new ResultadoPartido(p.equipoLocal(), p.equipoVisitante(), p.golesLocal(), p.golesVisitante()))
                .toList());
        return IntStream.range(0, filas.size())
                .mapToObj(i -> FilaTablaResponse.de(i + 1, idPorEquipo.get(filas.get(i).equipo()), filas.get(i)))
                .toList();
    }
}
