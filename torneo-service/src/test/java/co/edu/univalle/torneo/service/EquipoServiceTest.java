package co.edu.univalle.torneo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import co.edu.univalle.torneo.config.CuentasKeycloak;
import co.edu.univalle.torneo.config.CuentasKeycloak.CuentaCreada;
import co.edu.univalle.torneo.dto.EquipoInscritoResponse;
import co.edu.univalle.torneo.dto.EquipoRequest;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import co.edu.univalle.torneo.exception.ServicioNoDisponibleException;
import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.repository.EquipoRepository;

@ExtendWith(MockitoExtension.class)
class EquipoServiceTest {

    @Mock EquipoRepository equipos;
    @Mock AlmacenamientoService almacenamiento;
    @Mock CuentasKeycloak cuentas;
    @InjectMocks EquipoService service;

    @Test
    void rechazaNombreRepetido() {
        when(equipos.existsByNombreIgnoreCase("Barca")).thenReturn(true);
        assertThrows(ReglaDeNegocioException.class,
                () -> service.crear(new EquipoRequest("Barca", "delegado", null)));
        verify(equipos, never()).save(any());
        verifyNoInteractions(cuentas);
    }

    @Test
    void creaEquipoConNombreNuevo() {
        when(equipos.existsByNombreIgnoreCase("Barca")).thenReturn(false);
        when(equipos.save(any())).thenAnswer(i -> i.getArgument(0));
        assertEquals("Barca", service.crear(new EquipoRequest(" Barca ", "delegado", null)).nombre());
    }

    @Test
    void sinCorreoNoCreaCuentaEnKeycloak() {
        when(equipos.save(any())).thenAnswer(i -> conId(i.getArgument(0), 5L));

        EquipoInscritoResponse r = service.crear(new EquipoRequest("Barca", "delegado5", null));

        assertNull(r.contrasenaTemporal());
        verifyNoInteractions(cuentas);
    }

    @Test
    void conCorreoCreaLaCuentaDelDelegadoConElIdDelEquipoNuevo() {
        when(equipos.save(any())).thenAnswer(i -> conId(i.getArgument(0), 9L));
        when(cuentas.crearDelegado("ana.perez", "ana@correo.co", 9L))
                .thenReturn(new CuentaCreada("u-1", "ana.perez", "Temporal2345"));

        EquipoInscritoResponse r = service.crear(new EquipoRequest("Visca Barça", " Ana.Perez ", " ana@correo.co "));

        assertEquals(9L, r.id());
        assertEquals("ana.perez", r.delegado());
        assertEquals("ana@correo.co", r.correoDelegado());
        assertEquals("Temporal2345", r.contrasenaTemporal());
    }

    @Test
    void siKeycloakFallaLaInscripcionFalla() {
        when(equipos.save(any())).thenAnswer(i -> conId(i.getArgument(0), 9L));
        when(cuentas.crearDelegado(any(), any(), any()))
                .thenThrow(new ServicioNoDisponibleException("Keycloak no respondió"));

        assertThrows(ServicioNoDisponibleException.class,
                () -> service.crear(new EquipoRequest("Visca Barça", "ana", "ana@correo.co")));
    }

    private static Equipo conId(Equipo e, Long id) {
        e.setId(id);
        return e;
    }
}
