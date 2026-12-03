package co.edu.univalle.torneo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import co.edu.univalle.torneo.dto.JugadorRequest;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.repository.JugadorRepository;

@ExtendWith(MockitoExtension.class)
class JugadorServiceTest {

    @Mock JugadorRepository jugadores;
    @Mock EquipoService equipos;
    @Mock AlmacenamientoService almacenamiento;
    @InjectMocks JugadorService service;

    @Test
    void mismoNumeroEnMismoEquipoSeRechaza() {
        when(equipos.buscar(1L)).thenReturn(new Equipo());
        when(jugadores.existsByEquipoIdAndNumero(1L, 10)).thenReturn(true);
        assertThrows(ReglaDeNegocioException.class,
                () -> service.inscribir(1L, new JugadorRequest("Ana", "123", 10)));
    }

    @Test
    void mismoNumeroEnOtroEquipoSeAcepta() {
        Equipo otro = new Equipo();
        otro.setId(2L);
        when(equipos.buscar(2L)).thenReturn(otro);
        when(jugadores.existsByEquipoIdAndNumero(2L, 10)).thenReturn(false);
        when(jugadores.save(any())).thenAnswer(i -> i.getArgument(0));
        assertEquals(10, service.inscribir(2L, new JugadorRequest("Beto", "456", 10)).numero());
    }
}
