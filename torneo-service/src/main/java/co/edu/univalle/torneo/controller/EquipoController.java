package co.edu.univalle.torneo.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import co.edu.univalle.torneo.dto.EquipoInscritoResponse;
import co.edu.univalle.torneo.dto.EquipoRequest;
import co.edu.univalle.torneo.dto.EquipoResponse;
import co.edu.univalle.torneo.service.EquipoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/equipos")
public class EquipoController {

    private final EquipoService service;

    public EquipoController(EquipoService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasRole('organizador')")
    @ResponseStatus(HttpStatus.CREATED)
    public EquipoInscritoResponse crear(@Valid @RequestBody EquipoRequest req) {
        return service.crear(req);
    }

    @PreAuthorize("hasRole('organizador') or (hasRole('delegado') and @frontera.esSuEquipo(#id, authentication))")
    @PostMapping(
            value = "/{id}/escudo",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public EquipoResponse subirEscudo(
            @PathVariable Long id,
            @RequestParam("archivo") MultipartFile archivo) {
        return service.subirEscudo(id, archivo);
    }

    @GetMapping("/{id}/escudo")
    public ResponseEntity<byte[]> escudo(@PathVariable Long id) {
        return RespuestaImagen.de(service.escudo(id));
    }

    @GetMapping
    public Page<EquipoResponse> listar(Pageable pageable) {
        return service.listar(pageable);
    }

    @GetMapping("/{id}")
    public EquipoResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @GetMapping("/habilitados")
    public List<EquipoResponse> habilitados() {
        return service.habilitados();
    }
}
