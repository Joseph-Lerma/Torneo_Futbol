package co.edu.univalle.torneo.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import co.edu.univalle.torneo.dto.PartidoResponse;
import co.edu.univalle.torneo.dto.ResultadoRequest;
import co.edu.univalle.torneo.service.ResultadoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/partidos/{id}/resultado")
public class ResultadoController {

    private final ResultadoService resultados;

    public ResultadoController(ResultadoService resultados) {
        this.resultados = resultados;
    }

    /** POST /api/partidos/{id}/resultado (RF-06) */
    @PostMapping
    @PreAuthorize("hasRole('organizador')")
    public PartidoResponse registrar(@PathVariable Long id, @Valid @RequestBody ResultadoRequest req) {
        return resultados.registrar(id, req);
    }

    /** PUT /api/partidos/{id}/resultado (RF-11) */
    @PutMapping
    @PreAuthorize("hasRole('organizador')")
    public PartidoResponse corregir(@PathVariable Long id, @Valid @RequestBody ResultadoRequest req) {
        return resultados.corregir(id, req);
    }
}
