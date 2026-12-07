package co.edu.univalle.torneo;

import static co.edu.univalle.torneo.MvcDePrueba.ORGANIZADOR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.sun.net.httpserver.HttpServer;

import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.repository.EquipoRepository;

/**
 * T-07: al consultar un equipo, torneo-service trae su posición de estadisticas-service por HTTP con el mismo token.
 * Si estadisticas-service tarda o falla, el equipo se devuelve sin posición y el fallo queda en el log.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class EstadisticasClienteTests {

    /** Hace de estadisticas-service: responde la fila de la tabla y guarda el token que recibió. */
    static final HttpServer ESTADISTICAS = iniciar();
    static final AtomicReference<String> TOKEN_RECIBIDO = new AtomicReference<>();
    /** Cómo responde: "bien", "lento" (5 s, más que la espera de 2 s) o "error" (503). */
    static final AtomicReference<String> MODO = new AtomicReference<>("bien");

    @DynamicPropertySource
    static void url(DynamicPropertyRegistry registro) {
        registro.add("estadisticas.url", () -> "http://localhost:" + ESTADISTICAS.getAddress().getPort());
    }

    @Autowired WebApplicationContext contexto;
    @Autowired EquipoRepository equipos;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MvcDePrueba.crear(contexto);
        TOKEN_RECIBIDO.set(null);
        MODO.set("bien");
    }

    @AfterAll
    static void apagar() {
        ESTADISTICAS.stop(0);
    }

    @Test
    void laRespuestaTraeLaPosicionYElTokenSeReenvia() throws Exception {
        mvc.perform(get("/api/equipos/{id}", equipo()).with(ORGANIZADOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.posicion").value(2))
                .andExpect(jsonPath("$.puntos").value(7));
        assertThat(TOKEN_RECIBIDO.get()).isEqualTo("Bearer token");
    }

    @Test
    void siEstadisticasTardaElEquipoSaleSinPosicionEnMenosDeTresSegundos(CapturedOutput salida) throws Exception {
        MODO.set("lento");
        Instant inicio = Instant.now();
        mvc.perform(get("/api/equipos/{id}", equipo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").exists())
                .andExpect(jsonPath("$.posicion").doesNotExist());
        assertThat(Duration.between(inicio, Instant.now())).isLessThan(Duration.ofSeconds(3));
        assertThat(salida.getOut()).contains("estadisticas-service no respondió la posición del equipo");
    }

    @Test
    void siEstadisticasFallaElEquipoSaleSinPosicion(CapturedOutput salida) throws Exception {
        MODO.set("error");
        mvc.perform(get("/api/equipos/{id}", equipo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.posicion").doesNotExist());
        assertThat(salida.getOut()).contains("estadisticas-service no respondió la posición del equipo");
    }

    private Long equipo() {
        Equipo e = new Equipo();
        e.setNombre("Cliente " + System.nanoTime());
        e.setDelegado("delegado");
        return equipos.save(e).getId();
    }

    private static HttpServer iniciar() {
        try {
            HttpServer servidor = HttpServer.create(new InetSocketAddress(0), 0);
            servidor.setExecutor(Executors.newCachedThreadPool());
            servidor.createContext("/api/tabla/", intercambio -> {
                TOKEN_RECIBIDO.set(intercambio.getRequestHeaders().getFirst("Authorization"));
                if (MODO.get().equals("error")) {
                    intercambio.sendResponseHeaders(503, -1);
                    intercambio.close();
                    return;
                }
                if (MODO.get().equals("lento")) {
                    try {
                        Thread.sleep(5_000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
                byte[] cuerpo = "{\"posicion\":2,\"equipo\":\"X\",\"puntos\":7}".getBytes(StandardCharsets.UTF_8);
                intercambio.getResponseHeaders().add("Content-Type", "application/json");
                intercambio.sendResponseHeaders(200, cuerpo.length);
                intercambio.getResponseBody().write(cuerpo);
                intercambio.close();
            });
            servidor.start();
            return servidor;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}

