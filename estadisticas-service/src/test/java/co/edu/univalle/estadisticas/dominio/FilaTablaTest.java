package co.edu.univalle.estadisticas.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FilaTablaTest {

    private final FilaTabla antes = new FilaTabla("A", 3, 1, 1, 1, 4, 3);

    @ParameterizedTest(name = "quitar un {0}-{1} deja la fila como estaba")
    @CsvSource({"2, 0", "1, 1", "0, 3"})
    void quitarUnPartidoDeshaceLoQueSumo(int hechos, int recibidos) {
        assertThat(antes.sumarPartido(hechos, recibidos).quitarPartido(hechos, recibidos)).isEqualTo(antes);
    }
}
