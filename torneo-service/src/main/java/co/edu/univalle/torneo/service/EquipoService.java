
package co.edu.univalle.torneo.service;

import java.util.List;

import co.edu.univalle.torneo.dominio.ReglasHabilitacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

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

    public EquipoService(
            EquipoRepository equipos,
            AlmacenamientoService almacenamiento) {
        this.equipos = equipos;
        this.almacenamiento = almacenamiento;
    }

    @Transactional
    public EquipoResponse crear(EquipoRequest req) {
        if (equipos.existsByNombreIgnoreCase(req.nombre().trim())) {
            throw new ReglaDeNegocioException(
                    "Ya existe un equipo llamado " + req.nombre()
            );
        }

        Equipo e = new Equipo();
        e.setNombre(req.nombre().trim());
        e.setDelegado(req.delegado());

        return aResponse(equipos.save(e));
    }

    @Transactional(readOnly = true)
    public Page<EquipoResponse> listar(Pageable p) {
        return equipos.findAll(p).map(this::aResponse);
    }

    @Transactional(readOnly = true)
    public EquipoResponse obtener(Long id) {
        return aResponse(buscar(id));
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
        return new EquipoResponse(
                e.getId(),
                e.getNombre(),
                e.getDelegado(),
                e.getEscudoClave() != null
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
        Equipo e = buscar(id);

        if (e.getEscudoClave() == null) {
            throw new RecursoNoEncontradoException(
                    "El equipo no tiene escudo"
            );
        }

        return almacenamiento.descargar(e.getEscudoClave());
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


