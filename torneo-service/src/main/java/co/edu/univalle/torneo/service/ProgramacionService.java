package co.edu.univalle.torneo.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import co.edu.univalle.torneo.dto.PartidoResponse;
import co.edu.univalle.torneo.dto.ProgramacionRequest;
import co.edu.univalle.torneo.exception.RecursoNoEncontradoException;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import co.edu.univalle.torneo.model.EstadoPartido;
import co.edu.univalle.torneo.model.Partido;
import co.edu.univalle.torneo.repository.PartidoRepository;

@Service
public class ProgramacionService {

    private final PartidoRepository partidos;

    public ProgramacionService(PartidoRepository partidos) {
        this.partidos = partidos;
    }

    /** RF-05: asigna o cambia fecha, hora y escenario mientras el partido no tenga resultado. */
    @Transactional
    public PartidoResponse programar(Long partidoId, ProgramacionRequest req) {
        Partido p = partidos.findById(partidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Partido " + partidoId + " no existe"));
        if (p.getEstado() == EstadoPartido.FINALIZADO) {
            throw new ReglaDeNegocioException("No se puede reprogramar un partido que ya tiene resultado");
        }
        p.setFechaHora(req.fechaHora());
        p.setEscenario(req.escenario());
        return PartidoResponse.de(p);
    }
}
