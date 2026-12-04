package co.edu.univalle.torneo.dto;

import java.util.List;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Marcador y anotadores: un id de jugador por cada gol, repetido si marcó más de uno. */
public record ResultadoRequest(
        @Min(0) int golesLocal,
        @Min(0) int golesVisitante,
        @NotNull List<@NotNull Long> anotadores) {}
