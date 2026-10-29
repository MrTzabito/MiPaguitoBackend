package com.mrtabito.mipaguitov1.trabajadores.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class TrabajadoresDtos {

    private TrabajadoresDtos() {
    }

    public record CrearTrabajadorRequest(
            @NotBlank(message = "El nombre es obligatorio.") @Size(max = 120) String nombre,
            @NotBlank(message = "El teléfono es obligatorio.") @Size(max = 20) String telefono,
            @NotBlank(message = "El usuario es obligatorio.") @Size(max = 160) String usuario,
            @NotBlank(message = "La clave temporal es obligatoria.")
            @Size(min = 8, max = 72, message = "La clave temporal debe tener entre 8 y 72 caracteres.") String claveTemporal) {
    }

    public record EditarTrabajadorRequest(
            @NotBlank(message = "El nombre es obligatorio.") @Size(max = 120) String nombre,
            @NotBlank(message = "El teléfono es obligatorio.") @Size(max = 20) String telefono,
            @NotBlank(message = "El usuario es obligatorio.") @Size(max = 160) String usuario) {
    }

    public record TrabajadorResponse(Long id, String nombre, String telefono, String usuario, boolean activo,
                                     Instant ultimoAcceso) {
    }

    public record CupoResponse(int maximo, String plan) {
    }

    public record ListaTrabajadoresResponse(List<TrabajadorResponse> trabajadores, CupoResponse cupo) {
    }

    public record CambiarContrasenaRequest(
            @NotBlank(message = "La contraseña es obligatoria.")
            @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres.") String contrasena) {
    }
}
