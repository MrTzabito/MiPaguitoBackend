package com.mrtabito.mipaguitov1.negocios.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

// Contratos HTTP de negocios. Jackson los escribe en snake_case
public final class NegociosDtos {

    private NegociosDtos() {
    }

    public record TitularRequest(
            @NotBlank(message = "El nombre del titular es obligatorio.") @Size(max = 120) String nombre,
            @NotBlank(message = "El teléfono del titular es obligatorio.") @Size(max = 20) String telefono,
            @NotBlank(message = "El correo del titular es obligatorio.")
            @Email(message = "El correo del titular no es válido.") @Size(max = 160) String email) {
    }

    public record CrearNegocioRequest(
            @NotBlank(message = "El nombre es obligatorio.") @Size(max = 120) String nombre,
            @NotBlank(message = "El rubro es obligatorio.") @Size(max = 60) String rubro,
            @NotBlank(message = "El distrito es obligatorio.") @Size(max = 80) String distrito,
            @NotBlank(message = "La dirección es obligatoria.") @Size(max = 200) String direccion,
            @NotBlank(message = "El RUC es obligatorio.") @Pattern(regexp = "\\d{11}", message = "El RUC tiene 11 dígitos.") String ruc,
            @NotNull(message = "Los datos del titular son obligatorios.") @Valid TitularRequest titular,
            @NotNull(message = "El plan es obligatorio.") Long planId) {
    }

    public record ActualizarNegocioRequest(
            @NotBlank(message = "El nombre es obligatorio.") @Size(max = 120) String nombre,
            @NotBlank(message = "El rubro es obligatorio.") @Size(max = 60) String rubro,
            @NotBlank(message = "El distrito es obligatorio.") @Size(max = 80) String distrito,
            @NotBlank(message = "La dirección es obligatoria.") @Size(max = 200) String direccion,
            @NotBlank(message = "El RUC es obligatorio.") @Pattern(regexp = "\\d{11}", message = "El RUC tiene 11 dígitos.") String ruc,
            @NotNull(message = "Los datos del titular son obligatorios.") @Valid TitularRequest titular) {
    }

    public record ActualizarMiNegocioRequest(
            @NotBlank(message = "El nombre es obligatorio.") @Size(max = 120) String nombre,
            @NotBlank(message = "El rubro es obligatorio.") @Size(max = 60) String rubro,
            @NotBlank(message = "El distrito es obligatorio.") @Size(max = 80) String distrito,
            @NotBlank(message = "La dirección es obligatoria.") @Size(max = 200) String direccion,
            @NotBlank(message = "El RUC es obligatorio.") @Pattern(regexp = "\\d{11}", message = "El RUC tiene 11 dígitos.") String ruc,
            @NotBlank(message = "El teléfono es obligatorio.") @Size(max = 20) String telefono) {
    }

    public record TitularResumen(String nombre, String telefono, String email) {
    }

    public record PlanResumen(Long id, String nombre, BigDecimal precio, int maxTrabajadores) {
    }

    public record SuscripcionResumen(Instant inicio, Instant fin) {
    }

    public record ResumenNegocio(Long id, String nombre, String rubro, String distrito, String direccion, String ruc,
                                 TitularResumen titular, boolean activo, Instant creadoEl, PlanResumen plan,
                                 SuscripcionResumen ultimaSuscripcion, long trabajadoresActivos) {
    }

    public record CuentaYape(String celularEnmascarado, String titularCuenta, boolean conectada) {
    }

    public record MiNegocioResponse(Long id, String nombre, String rubro, String distrito, String direccion,
                                    String ruc, String telefono, CuentaYape cuentaYape) {
    }

    public record CambiarContrasenaTitularRequest(
            @NotBlank(message = "La contraseña es obligatoria.")
            @Size(min = 8, max = 128, message = "La contraseña debe tener entre 8 y 128 caracteres.")
            String contrasena) {
    }
}
