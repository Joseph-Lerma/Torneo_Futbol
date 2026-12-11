package co.edu.univalle.torneo.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import co.edu.univalle.torneo.dto.PartidoResponse;
import co.edu.univalle.torneo.dto.ProgramacionRequest;
import co.edu.univalle.torneo.model.EstadoPartido;
import co.edu.univalle.torneo.service.PartidoConsultaService;
import co.edu.univalle.torneo.service.ProgramacionService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/partidos")
public class PartidoController {

    private final PartidoConsultaService consulta;
    private final ProgramacionService programacion;

    public PartidoController(PartidoConsultaService consulta, ProgramacionService programacion) {
        this.consulta = consulta;
        this.programacion = programacion;
    }

    /** GET /api/partidos?jornada=&equipoId=&estado=&page=&size= (RF-10) */
    @GetMapping
    public Page<PartidoResponse> calendario(@RequestParam(required = false) Integer jornada,
                                            @RequestParam(required = false) Long equipoId,
                                            @RequestParam(required = false) EstadoPartido estado,
                                            @PageableDefault(size = 10, sort = {"jornada", "id"}) Pageable pagina) {
        return consulta.buscar(jornada, equipoId, estado, pagina);
    }

    /** PUT /api/partidos/{id}/programacion (RF-05) */
    @PutMapping("/{id}/programacion")
    @PreAuthorize("hasRole('organizador')")
    public PartidoResponse programar(@PathVariable Long id, @Valid @RequestBody ProgramacionRequest req) {
        return programacion.programar(id, req);
    }
}
