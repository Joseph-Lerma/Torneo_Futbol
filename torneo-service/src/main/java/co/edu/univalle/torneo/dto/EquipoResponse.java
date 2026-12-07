package co.edu.univalle.torneo.dto;

/** posicion y puntos vienen de estadisticas-service (T-07); son null si no hay datos o no respondió. */
public record EquipoResponse(Long id, String nombre, String delegado, boolean tieneEscudo,
                             Integer posicion, Integer puntos) {}
