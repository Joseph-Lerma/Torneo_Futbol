package co.edu.univalle.torneo.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import co.edu.univalle.torneo.dto.JugadorRequest;
import co.edu.univalle.torneo.dto.JugadorResponse;
import co.edu.univalle.torneo.service.JugadorService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class JugadorController {

    private final JugadorService service;

    public JugadorController(JugadorService service) {
        this.service = service;
    }

    @PostMapping("/equipos/{equipoId}/jugadores")
    @PreAuthorize("hasRole('organizador') or (hasRole('delegado') and @frontera.esSuEquipo(#equipoId, authentication))")
    @ResponseStatus(HttpStatus.CREATED)
    public JugadorResponse inscribir(@PathVariable Long equipoId, @Valid @RequestBody JugadorRequest req) {
        return service.inscribir(equipoId, req);
    }

    @GetMapping("/equipos/{equipoId}/jugadores")
    public List<JugadorResponse> plantilla(@PathVariable Long equipoId) {
        return service.plantilla(equipoId);
    }

    @PreAuthorize("hasRole('organizador') or (hasRole('delegado') and @frontera.esSuJugador(#id, authentication))")
    @PostMapping(value = "/jugadores/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public JugadorResponse subirFoto(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo) {
        return service.subirFoto(id, archivo);
    }

    @GetMapping("/jugadores/{id}/foto")
    public ResponseEntity<byte[]> foto(@PathVariable Long id) {
        return RespuestaImagen.de(service.foto(id));
    }
}


