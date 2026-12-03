package co.edu.univalle.torneo.dto;

public record JugadorResponse(Long id, String nombre, String documento, int numero,
                              Long equipoId, boolean tieneFoto) {}
