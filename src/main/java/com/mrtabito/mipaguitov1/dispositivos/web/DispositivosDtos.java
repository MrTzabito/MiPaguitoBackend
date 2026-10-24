package com.mrtabito.mipaguitov1.dispositivos.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class DispositivosDtos {

    private DispositivosDtos() {
    }

    public record CrearDispositivoRequest(
            @NotBlank(message = "El nombre del celular es obligatorio.") @Size(max = 80) String nombre,
            @Size(max = 20) String celularEnmascarado,
            @Size(max = 120) String titularCuenta) {
    }

    public record DispositivoResponse(Long id, String nombre, String celularEnmascarado, boolean activo,
                                      Instant ultimoUso) {
    }

    // El token solo aparece en esta respuesta
    public record DispositivoCreado(Long id, String token) {
    }
}
