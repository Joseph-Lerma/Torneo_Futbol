package co.edu.univalle.torneo.dominio;

import java.util.List;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;

/** RF-06: cada gol tiene un anotador del equipo que lo marcó. Sin Spring, para probarlo solo. */
public final class ValidadorResultado {

    private ValidadorResultado() {}

    /**
     * @param equipoDeCadaGol el equipo de cada anotador, uno por gol
     */
    public static void validar(Long localId, int golesLocal, Long visitanteId, int golesVisitante,
                               List<Long> equipoDeCadaGol) {
        long delLocal = equipoDeCadaGol.stream().filter(localId::equals).count();
        long delVisitante = equipoDeCadaGol.stream().filter(visitanteId::equals).count();
        if (delLocal + delVisitante != equipoDeCadaGol.size()) {
            throw new ReglaDeNegocioException("Hay anotadores que no juegan este partido");
        }
        if (delLocal != golesLocal) {
            throw new ReglaDeNegocioException(
                    "El local marcó " + golesLocal + " goles y tiene " + delLocal + " anotadores");
        }
        if (delVisitante != golesVisitante) {
            throw new ReglaDeNegocioException(
                    "El visitante marcó " + golesVisitante + " goles y tiene " + delVisitante + " anotadores");
        }
    }
}

