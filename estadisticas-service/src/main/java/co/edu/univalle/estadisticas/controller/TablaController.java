package co.edu.univalle.estadisticas.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import co.edu.univalle.estadisticas.dto.FilaTablaResponse;
import co.edu.univalle.estadisticas.service.TablaService;

@RestController
@RequestMapping("/api/tabla")
public class TablaController {

    private final TablaService tabla;

    public TablaController(TablaService tabla) {
        this.tabla = tabla;
    }

    @GetMapping
    public List<FilaTablaResponse> tabla() {
        return tabla.tabla();
    }
}
