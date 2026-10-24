package com.mrtabito.mipaguitov1.validaciones.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ValidacionesDtos {

    private ValidacionesDtos() {
    }

    public record ValidarRequest(
            @NotNull(message = "El código de seguridad es obligatorio.")
            @Pattern(regexp = "\\d{3}", message = "El código de seguridad tiene 3 dígitos.") String codigoSeguridad,
            Long pagoId) {
    }

    public record Validacion(Long pagoId, BigDecimal monto, String nombrePagador, Instant fecha,
                             String validadoPor, Instant validadoEl, boolean propia) {
    }

    // Sin código de seguridad: el trabajador elige cuál de los candidatos es el cobro
    public record CandidatoPago(Long pagoId, BigDecimal monto, String nombrePagador, Instant fecha) {
    }

    // resultado: validado | ya_validado | varios | no_encontrado
    public record ResultadoValidacion(String resultado, Validacion validacion, List<CandidatoPago> candidatos) {
    }
}
