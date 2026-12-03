package co.edu.univalle.torneo.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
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
    @ResponseStatus(HttpStatus.CREATED)
    public JugadorResponse inscribir(@PathVariable Long equipoId, @Valid @RequestBody JugadorRequest req) {
        return service.inscribir(equipoId, req);
    }

    @GetMapping("/equipos/{equipoId}/jugadores")
    public List<JugadorResponse> plantilla(@PathVariable Long equipoId) {
        return service.plantilla(equipoId);
    }
}
