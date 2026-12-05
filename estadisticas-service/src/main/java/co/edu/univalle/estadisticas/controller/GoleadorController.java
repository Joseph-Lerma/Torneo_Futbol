package co.edu.univalle.estadisticas.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import co.edu.univalle.estadisticas.dto.GoleadorResponse;
import co.edu.univalle.estadisticas.service.TablaService;

@RestController
@RequestMapping("/api/goleadores")
public class GoleadorController {

    private final TablaService tabla;

    public GoleadorController(TablaService tabla) {
        this.tabla = tabla;
    }

    @GetMapping
    public List<GoleadorResponse> goleadores() {
        return tabla.goleadores();
    }
}
