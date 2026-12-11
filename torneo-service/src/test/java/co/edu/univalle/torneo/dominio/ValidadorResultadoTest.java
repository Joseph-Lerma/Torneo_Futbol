package co.edu.univalle.torneo.dominio;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;

class ValidadorResultadoTest {

    static final Long LOCAL = 1L, VISITANTE = 2L, OTRO = 3L;

    @Test
    void unTresAUnoConTresAnotadoresSeRechaza() {
        var ex = assertThrows(ReglaDeNegocioException.class, () ->
                ValidadorResultado.validar(LOCAL, 3, VISITANTE, 1, List.of(LOCAL, LOCAL, VISITANTE)));
        assertEquals("El local marcó 3 goles y tiene 2 anotadores", ex.getMessage());
    }

    @Test
    void unTresAUnoConCuatroAnotadoresSeAcepta() {
        assertDoesNotThrow(() ->
                ValidadorResultado.validar(LOCAL, 3, VISITANTE, 1, List.of(LOCAL, LOCAL, LOCAL, VISITANTE)));
    }

    @Test
    void unAnotadorDeOtroEquipoSeRechaza() {
        assertThrows(ReglaDeNegocioException.class, () ->
                ValidadorResultado.validar(LOCAL, 1, VISITANTE, 0, List.of(OTRO)));
    }

    @Test
    void losGolesDelVisitanteTambienSeCuentan() {
        assertThrows(ReglaDeNegocioException.class, () ->
                ValidadorResultado.validar(LOCAL, 0, VISITANTE, 2, List.of(VISITANTE)));
    }
}

