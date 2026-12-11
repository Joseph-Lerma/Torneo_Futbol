package co.edu.univalle.torneo.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * delegado es el usuario del delegado en Keycloak. Si llega correoDelegado, torneo-service
 * crea esa cuenta en Keycloak (rol delegado, equipo_id del equipo nuevo, contraseña temporal).
 * Sin correo solo se guarda el nombre, como antes (lo usan los guiones de siembra y medición).
 */
public record EquipoRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 60, message = "Máximo 60 caracteres")
        String nombre,
        @NotBlank(message = "El delegado es obligatorio")
        @Size(max = 60, message = "Máximo 60 caracteres")
        String delegado,
        @Email(message = "El correo del delegado no es válido")
        String correoDelegado
) {
    public boolean conCuenta() {
        return correoDelegado != null && !correoDelegado.isBlank();
    }
}
