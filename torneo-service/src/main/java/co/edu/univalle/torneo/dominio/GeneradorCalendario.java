package co.edu.univalle.torneo.dominio;

import java.util.ArrayList;
import java.util.List;

/** RF-04: todos contra todos a una vuelta, método del círculo. */
public final class GeneradorCalendario {

    public record Emparejamiento(int jornada, Long localId, Long visitanteId) {}

    private GeneradorCalendario() {}

    public static List<Emparejamiento> generar(List<Long> equipos) {
        if (equipos.size() < 2) {
            throw new IllegalArgumentException("Se necesitan al menos 2 equipos");
        }
        List<Long> lista = new ArrayList<>(equipos);
        if (lista.size() % 2 != 0) {
            lista.add(null); // descanso
        }
        int n = lista.size();
        List<Emparejamiento> partidos = new ArrayList<>();

        for (int ronda = 0; ronda < n - 1; ronda++) {
            for (int i = 0; i < n / 2; i++) {
                Long a = lista.get(i);
                Long b = lista.get(n - 1 - i);
                if (a == null || b == null) continue;               // a quien le toca el descanso no juega
                boolean invertir = ronda % 2 == 1 && i == 0;        // alterna la localía del equipo fijo
                partidos.add(invertir
                        ? new Emparejamiento(ronda + 1, b, a)
                        : new Emparejamiento(ronda + 1, a, b));
            }
            lista.add(1, lista.remove(n - 1)); // rotan todos menos el primero
        }
        return partidos;
    }
}
