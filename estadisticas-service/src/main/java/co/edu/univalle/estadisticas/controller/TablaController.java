package co.edu.univalle.estadisticas.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import co.edu.univalle.estadisticas.dto.FilaTablaResponse;
import co.edu.univalle.estadisticas.service.TablaContrasteService;
import co.edu.univalle.estadisticas.service.TablaService;

@RestController
@RequestMapping("/api/tabla")
public class TablaController {

    private final TablaService tabla;
    private final TablaContrasteService contraste;

    public TablaController(TablaService tabla, TablaContrasteService contraste) {
        this.tabla = tabla;
        this.contraste = contraste;
    }

    @GetMapping
    public List<FilaTablaResponse> tabla() {
        return tabla.tabla();
    }

    /** T-12: la misma tabla, recalculada en cada consulta. Solo para la medición comparativa. */
    @GetMapping("/contraste")
    public List<FilaTablaResponse> contraste() {
        return contraste.tabla();
    }

    @GetMapping("/{equipoId}")
    public FilaTablaResponse fila(@PathVariable Long equipoId) {
        return tabla.fila(equipoId);
    }
}

