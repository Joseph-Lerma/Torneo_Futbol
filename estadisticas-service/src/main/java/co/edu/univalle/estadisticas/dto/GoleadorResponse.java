package co.edu.univalle.estadisticas.dto;

import co.edu.univalle.estadisticas.model.Goleador;

public record GoleadorResponse(int posicion, Long jugadorId, String nombre, int numero, String equipo, int goles) {

    public static GoleadorResponse de(int posicion, Goleador g) {
        return new GoleadorResponse(posicion, g.getJugadorId(), g.getNombre(), g.getNumero(), g.getEquipo(), g.getGoles());
    }
}
