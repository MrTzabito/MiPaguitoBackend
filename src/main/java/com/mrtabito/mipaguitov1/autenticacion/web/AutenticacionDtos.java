package com.mrtabito.mipaguitov1.autenticacion.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

// Contratos HTTP de autenticación. Jackson los escribe en snake_case
public final class AutenticacionDtos {

    private AutenticacionDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "El usuario es obligatorio.") String usuario,
            @NotBlank(message = "La contraseña es obligatoria.") String contrasena) {
    }

    public record CambiarContrasenaRequest(
            @NotBlank(message = "La contraseña actual es obligatoria.") String actual,
            @NotBlank(message = "La contraseña nueva es obligatoria.")
            @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres.") String nueva) {
    }

    public record SesionResponse(String accessToken, String tokenType, long expiraEn, UsuarioResponse usuario) {
    }

    public record UsuarioResponse(Long id, String nombre, String rol, String identificador,
                                  NegocioResponse negocio) {
    }

    public record NegocioResponse(Long id, String nombre, String acceso, Instant suscripcionVenceEl) {
    }
}
