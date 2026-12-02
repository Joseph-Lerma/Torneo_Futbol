package co.edu.univalle.torneo.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import co.edu.univalle.torneo.dto.EquipoRequest;
import co.edu.univalle.torneo.dto.EquipoResponse;
import co.edu.univalle.torneo.exception.RecursoNoEncontradoException;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.repository.EquipoRepository;

@Service
public class EquipoService {

    private final EquipoRepository equipos;

    public EquipoService(EquipoRepository equipos) {
        this.equipos = equipos;
    }

    @Transactional
    public EquipoResponse crear(EquipoRequest req) {
        if (equipos.existsByNombreIgnoreCase(req.nombre().trim())) {
            throw new ReglaDeNegocioException("Ya existe un equipo llamado " + req.nombre());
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
                .orElseThrow(() -> new RecursoNoEncontradoException("Equipo " + id + " no existe"));
    }

    EquipoResponse aResponse(Equipo e) {
        return new EquipoResponse(e.getId(), e.getNombre(), e.getDelegado(), e.getEscudoClave() != null);
    }
}
