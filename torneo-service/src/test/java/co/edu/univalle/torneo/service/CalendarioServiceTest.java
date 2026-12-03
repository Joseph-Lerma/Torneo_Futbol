package co.edu.univalle.torneo.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.repository.EquipoRepository;
import co.edu.univalle.torneo.repository.PartidoRepository;

@ExtendWith(MockitoExtension.class)
class CalendarioServiceTest {

    @Mock PartidoRepository partidos;
    @Mock EquipoRepository equipos;
    @InjectMocks CalendarioService service;

    @Test
    void conUnSoloEquipoHabilitadoNoSeGenera() {
        when(partidos.count()).thenReturn(0L);
        when(equipos.findHabilitados(7L)).thenReturn(List.of(new Equipo()));
        assertThrows(ReglaDeNegocioException.class, () -> service.generar());
    }
}
