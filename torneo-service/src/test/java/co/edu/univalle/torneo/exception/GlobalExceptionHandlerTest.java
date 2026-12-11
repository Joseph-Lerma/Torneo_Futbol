
package co.edu.univalle.torneo.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new DemoController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void bodyInvalido_devuelve400ConDetallePorCampo() throws Exception {
        mockMvc.perform(post("/demo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detalles.nombre")
                        .value("El nombre es obligatorio"));
    }

    @Test
    void jsonMalformado_devuelve400() throws Exception {
        mockMvc.perform(post("/demo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{nombre"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void recursoNoEncontrado_devuelve404() throws Exception {
        mockMvc.perform(get("/demo/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe"));
    }

    @Test
    void reglaDeNegocio_devuelve409() throws Exception {
        mockMvc.perform(get("/demo/regla"))
                .andExpect(status().isConflict());
    }

    @Test
    void sinElRolPedido_devuelve403() throws Exception {
        mockMvc.perform(get("/demo/prohibido"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("No tiene permiso para esta operación"));
    }

    @Test
    void errorInesperado_devuelve500SinFiltrarDetalles()
            throws Exception {
        mockMvc.perform(get("/demo/error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje")
                        .value("Error interno del servidor"));
    }

    @Test
    void metodoNoPermitido_devuelve405() throws Exception {
        mockMvc.perform(post("/demo/error"))
                .andExpect(status().isMethodNotAllowed());
    }

    @RestController
    @RequestMapping("/demo")
    static class DemoController {

        public record DemoRequest(
                @NotBlank(message = "El nombre es obligatorio")
                String nombre
        ) {}

        @PostMapping
        public ResponseEntity<Void> crear(
                @Valid @RequestBody DemoRequest req) {
            return ResponseEntity.ok().build();
        }

        @GetMapping("/no-existe")
        public void noExiste() {
            throw new RecursoNoEncontradoException("No existe");
        }

        @GetMapping("/regla")
        public void regla() {
            throw new ReglaDeNegocioException("Regla violada");
        }

        @GetMapping("/prohibido")
        public void prohibido() {
            throw new AccessDeniedException("Access Denied");
        }

        @GetMapping("/error")
        public void error() {
            throw new IllegalStateException("boom");
        }
    }
}
