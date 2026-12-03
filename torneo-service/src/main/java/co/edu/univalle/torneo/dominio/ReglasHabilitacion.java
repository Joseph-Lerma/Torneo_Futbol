package co.edu.univalle.torneo.dominio;

/** RF-03: un equipo queda habilitado con al menos siete jugadores. */
public final class ReglasHabilitacion {

    public static final int MINIMO_JUGADORES = 7;

    private ReglasHabilitacion() {}

    public static boolean estaHabilitado(long jugadores) {
        return jugadores >= MINIMO_JUGADORES;
    }
}
