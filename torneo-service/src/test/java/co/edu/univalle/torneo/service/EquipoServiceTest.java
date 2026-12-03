package co.edu.univalle.torneo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import co.edu.univalle.torneo.dto.EquipoRequest;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import co.edu.univalle.torneo.repository.EquipoRepository;

@ExtendWith(MockitoExtension.class)
class EquipoServiceTest {

    @Mock EquipoRepository equipos;
    @Mock AlmacenamientoService almacenamiento;
    @InjectMocks EquipoService service;

    @Test
    void rechazaNombreRepetido() {
        when(equipos.existsByNombreIgnoreCase("Barca")).thenReturn(true);
        assertThrows(ReglaDeNegocioException.class,
                () -> service.crear(new EquipoRequest("Barca", "delegado")));
        verify(equipos, never()).save(any());
    }

    @Test
    void creaEquipoConNombreNuevo() {
        when(equipos.existsByNombreIgnoreCase("Barca")).thenReturn(false);
        when(equipos.save(any())).thenAnswer(i -> i.getArgument(0));
        assertEquals("Barca", service.crear(new EquipoRequest(" Barca ", "delegado")).nombre());
    }
}
