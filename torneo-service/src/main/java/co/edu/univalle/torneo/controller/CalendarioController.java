package co.edu.univalle.torneo.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import co.edu.univalle.torneo.dto.CalendarioResumen;
import co.edu.univalle.torneo.service.CalendarioService;

@RestController
@RequestMapping("/api/calendario")
public class CalendarioController {

    private final CalendarioService service;

    public CalendarioController(CalendarioService service) {
        this.service = service;
    }

    @PostMapping("/generar")
    @PreAuthorize("hasRole('organizador')")
    @ResponseStatus(HttpStatus.CREATED)
    public CalendarioResumen generar() {
        return service.generar();
    }
}
