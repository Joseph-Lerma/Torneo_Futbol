package co.edu.univalle.torneo.dominio;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ReglasHabilitacionTest {
    @Test void seisJugadoresNoHabilitan() { assertFalse(ReglasHabilitacion.estaHabilitado(6)); }
    @Test void sieteJugadoresHabilitan()  { assertTrue(ReglasHabilitacion.estaHabilitado(7)); }
    @Test void sinJugadoresNoHabilita()   { assertFalse(ReglasHabilitacion.estaHabilitado(0)); }
}
