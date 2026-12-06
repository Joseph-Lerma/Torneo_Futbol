package co.edu.univalle.estadisticas.dto;

import co.edu.univalle.estadisticas.dominio.FilaTabla;
import co.edu.univalle.estadisticas.model.PosicionEquipo;

public record FilaTablaResponse(int posicion, Long equipoId, String equipo, int jugados, int ganados, int empatados,
                                int perdidos, int golesAFavor, int golesEnContra, int diferenciaGoles,
                                int puntos) {

    public static FilaTablaResponse de(int posicion, PosicionEquipo p) {
        return de(posicion, p.getEquipoId(), p.aFila());
    }

    public static FilaTablaResponse de(int posicion, Long equipoId, FilaTabla f) {
        return new FilaTablaResponse(posicion, equipoId, f.equipo(), f.jugados(), f.ganados(), f.empatados(),
                f.perdidos(), f.golesAFavor(), f.golesEnContra(), f.diferenciaDeGoles(), f.puntos());
    }
}
