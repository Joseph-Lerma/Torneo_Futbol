package co.edu.univalle.torneo.repository;

import co.edu.univalle.torneo.TestcontainersConfiguration;
import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.model.Jugador;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class EquiposHabilitadosTests {

    @Autowired
    EquipoRepository equipos;
    @Autowired JugadorRepository jugadores;

    @Test
    void apareceAlInscribirElSeptimo() {
        Equipo e = new Equipo();
        e.setNombre("Limite");
        e.setDelegado("delegado");
        e = equipos.save(e);
        for (int n = 1; n <= 6; n++) jugadores.save(jugador(e, n));
        assertTrue(equipos.findHabilitados(7).stream().noneMatch(x -> x.getNombre().equals("Limite")));

        jugadores.save(jugador(e, 7));
        assertTrue(equipos.findHabilitados(7).stream().anyMatch(x -> x.getNombre().equals("Limite")));
    }

    private Jugador jugador(Equipo e, int n) {
        Jugador j = new Jugador();
        j.setNombre("J" + n);
        j.setDocumento("LIM-" + n);
        j.setNumero(n);
        j.setEquipo(e);
        return j;
    }
}
