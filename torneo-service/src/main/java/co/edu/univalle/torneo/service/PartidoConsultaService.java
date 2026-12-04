package co.edu.univalle.torneo.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import co.edu.univalle.torneo.dto.PartidoResponse;
import co.edu.univalle.torneo.model.EstadoPartido;
import co.edu.univalle.torneo.repository.PartidoRepository;

@Service
public class PartidoConsultaService {

    private final PartidoRepository partidos;

    public PartidoConsultaService(PartidoRepository partidos) {
        this.partidos = partidos;
    }

    @Transactional(readOnly = true)
    public Page<PartidoResponse> buscar(Integer jornada, Long equipoId, EstadoPartido estado, Pageable pagina) {
        return partidos.buscar(jornada, equipoId, estado, pagina).map(PartidoResponse::de);
    }
}
