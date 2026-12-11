
package co.edu.univalle.torneo.service;

import java.util.List;
import java.util.Locale;

import co.edu.univalle.torneo.config.CuentasKeycloak;
import co.edu.univalle.torneo.config.CuentasKeycloak.CuentaCreada;
import co.edu.univalle.torneo.config.EstadisticasCliente;
import co.edu.univalle.torneo.config.EstadisticasCliente.PosicionEnTabla;
import co.edu.univalle.torneo.dominio.ReglasHabilitacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import co.edu.univalle.torneo.dto.EquipoInscritoResponse;
import co.edu.univalle.torneo.dto.EquipoRequest;
import co.edu.univalle.torneo.dto.EquipoResponse;
import co.edu.univalle.torneo.exception.RecursoNoEncontradoException;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.repository.EquipoRepository;

@Service
public class EquipoService {

    private final EquipoRepository equipos;
    private final AlmacenamientoService almacenamiento;
    private final EstadisticasCliente estadisticas;
    private final CuentasKeycloak cuentas;

    public EquipoService(
            EquipoRepository equipos,
            AlmacenamientoService almacenamiento,
            EstadisticasCliente estadisticas,
            CuentasKeycloak cuentas) {
        this.equipos = equipos;
        this.almacenamiento = almacenamiento;
        this.estadisticas = estadisticas;
        this.cuentas = cuentas;
    }

    /**
     * Inscribe el equipo y, si viene el correo del delegado, le crea la cuenta en Keycloak con el
     * equipo_id del equipo nuevo. Si Keycloak rechaza la cuenta o no responde, el equipo tampoco
     * queda inscrito (la transacción se revierte); si la transacción se revierte después de crear
     * la cuenta, la cuenta se borra.
     */
    @Transactional
    public EquipoInscritoResponse crear(EquipoRequest req) {
        if (equipos.existsByNombreIgnoreCase(req.nombre().trim())) {
            throw new ReglaDeNegocioException(
                    "Ya existe un equipo llamado " + req.nombre()
            );
        }

        // Keycloak guarda los usuarios en minúscula; se guarda igual para que coincidan
        String delegado = req.conCuenta()
                ? req.delegado().trim().toLowerCase(Locale.ROOT)
                : req.delegado().trim();

        Equipo e = new Equipo();
        e.setNombre(req.nombre().trim());
        e.setDelegado(delegado);
        Equipo guardado = equipos.save(e);

        if (!req.conCuenta()) {
            return inscrito(guardado, null, null);
        }
        String correo = req.correoDelegado().trim();
        CuentaCreada cuenta = cuentas.crearDelegado(delegado, correo, guardado.getId());
        siSeRevierte(() -> cuentas.eliminar(cuenta.usuarioId()));
        return inscrito(guardado, correo, cuenta.contrasenaTemporal());
    }

    private EquipoInscritoResponse inscrito(Equipo e, String correo, String contrasenaTemporal) {
        return new EquipoInscritoResponse(e.getId(), e.getNombre(), e.getDelegado(),
                e.getEscudoClave() != null, correo, contrasenaTemporal);
    }

    private static void siSeRevierte(Runnable deshacer) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int estado) {
                    if (estado == STATUS_ROLLED_BACK) {
                        deshacer.run();
                    }
                }
            });
        }
    }

    @Transactional(readOnly = true)
    public Page<EquipoResponse> listar(Pageable p) {
        return equipos.findAll(p).map(this::aResponse);
    }

    @Transactional(readOnly = true)
    public EquipoResponse obtener(Long id) {
        return aResponse(buscar(id), estadisticas.posicion(id).orElse(null));
    }

    public Equipo buscar(Long id) {
        return equipos.findById(id)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Equipo " + id + " no existe"
                        )
                );
    }

    EquipoResponse aResponse(Equipo e) {
        return aResponse(e, null);
    }

    private EquipoResponse aResponse(Equipo e, PosicionEnTabla tabla) {
        return new EquipoResponse(
                e.getId(),
                e.getNombre(),
                e.getDelegado(),
                e.getEscudoClave() != null,
                tabla == null ? null : tabla.posicion(),
                tabla == null ? null : tabla.puntos()
        );
    }

    @Transactional
    public EquipoResponse subirEscudo(Long id, MultipartFile archivo) {
        Equipo e = buscar(id);

        e.setEscudoClave(
                almacenamiento.subir("escudos/" + id, archivo)
        );

        return aResponse(e);
    }

    @Transactional(readOnly = true)
    public ResponseBytes<GetObjectResponse> escudo(Long id) {
        return almacenamiento.descargar(buscar(id).getEscudoClave(), "El equipo no tiene escudo");
    }

    @Transactional(readOnly = true)
    public List<EquipoResponse> habilitados() {
        return equipos.findHabilitados(
                        ReglasHabilitacion.MINIMO_JUGADORES
                ).stream()
                .map(this::aResponse)
                .toList();
    }
}

