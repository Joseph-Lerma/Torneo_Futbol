package co.edu.univalle.torneo.dto;

import java.time.LocalDateTime;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProgramacionRequest(
        @NotNull LocalDateTime fechaHora,
        @NotBlank @Size(max = 100) String escenario) {}
