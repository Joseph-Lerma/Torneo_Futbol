package co.edu.univalle.torneo.dominio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class GeneradorCalendarioTest {

    private List<Long> equipos(int n) {
        return LongStream.rangeClosed(1, n).boxed().toList();
    }

    @Test
    void ochoEquiposDan28PartidosEn7JornadasDe4() {
        var p = GeneradorCalendario.generar(equipos(8));
        assertEquals(28, p.size());
        assertEquals(7, p.stream().mapToInt(GeneradorCalendario.Emparejamiento::jornada).max().getAsInt());
        for (int j = 1; j <= 7; j++) {
            int jornada = j;
            assertEquals(4, p.stream().filter(e -> e.jornada() == jornada).count());
        }
    }

    @Test
    void cadaParejaApareceUnaSolaVez() {
        for (int n : new int[] {8, 5}) {
            Set<String> parejas = new HashSet<>();
            for (var e : GeneradorCalendario.generar(equipos(n))) {
                long a = Math.min(e.localId(), e.visitanteId());
                long b = Math.max(e.localId(), e.visitanteId());
                assertTrue(parejas.add(a + "-" + b), "pareja repetida " + a + "-" + b);
            }
            assertEquals(n * (n - 1) / 2, parejas.size());
        }
    }

    @Test
    void nadieJuegaDosVecesEnLaMismaJornada() {
        for (int n : new int[] {8, 5}) {
            Map<Integer, Set<Long>> porJornada = new HashMap<>();
            for (var e : GeneradorCalendario.generar(equipos(n))) {
                Set<Long> s = porJornada.computeIfAbsent(e.jornada(), k -> new HashSet<>());
                assertTrue(s.add(e.localId()));
                assertTrue(s.add(e.visitanteId()));
            }
        }
    }

    @Test
    void cincoEquiposDan10PartidosEn5Jornadas() {
        var p = GeneradorCalendario.generar(equipos(5));
        assertEquals(10, p.size());
        assertEquals(5, p.stream().mapToInt(GeneradorCalendario.Emparejamiento::jornada).max().getAsInt());
    }

    @Test
    void menosDeDosEquiposFalla() {
        assertThrows(IllegalArgumentException.class, () -> GeneradorCalendario.generar(List.of(1L)));
    }
}
