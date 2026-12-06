package co.edu.univalle.estadisticas.dominio;

public record FilaTabla(String equipo, int jugados, int ganados, int empatados, int perdidos,
                        int golesAFavor, int golesEnContra) {

    public static final int PUNTOS_VICTORIA = 3;
    public static final int PUNTOS_EMPATE = 1;

    public static FilaTabla vacia(String equipo) {
        return new FilaTabla(equipo, 0, 0, 0, 0, 0, 0);
    }

    public int diferenciaDeGoles() {
        return golesAFavor - golesEnContra;
    }

    public int puntos() {
        return ganados * PUNTOS_VICTORIA + empatados * PUNTOS_EMPATE;
    }

    /** Deshace un partido ya sumado (corrección de resultado, HU-17), con las mismas reglas de sumarPartido. */
    public FilaTabla quitarPartido(int golesHechos, int golesRecibidos) {
        FilaTabla partido = vacia(equipo).sumarPartido(golesHechos, golesRecibidos);
        return new FilaTabla(equipo,
                jugados - partido.jugados,
                ganados - partido.ganados,
                empatados - partido.empatados,
                perdidos - partido.perdidos,
                golesAFavor - partido.golesAFavor,
                golesEnContra - partido.golesEnContra);
    }

    public FilaTabla sumarPartido(int golesHechos, int golesRecibidos) {
        boolean gano = golesHechos > golesRecibidos;
        boolean empato = golesHechos == golesRecibidos;
        return new FilaTabla(
                equipo,
                jugados + 1,
                ganados + (gano ? 1 : 0),
                empatados + (empato ? 1 : 0),
                perdidos + (!gano && !empato ? 1 : 0),
                golesAFavor + golesHechos,
                golesEnContra + golesRecibidos);
    }
}
