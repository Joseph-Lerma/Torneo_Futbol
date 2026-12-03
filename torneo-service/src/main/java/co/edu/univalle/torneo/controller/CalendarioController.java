package co.edu.univalle.torneo.controller;

import org.springframework.http.HttpStatus;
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
    @ResponseStatus(HttpStatus.CREATED)
    public CalendarioResumen generar() {
        return service.generar();
    }
}
