package com.mrtabito.mipaguitov1.ingesta.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class IngestaDtos {

    private IngestaDtos() {
    }

    public record IngestaPagoRequest(
            @NotBlank(message = "El identificador del pago es obligatorio.") @Size(max = 100) String idExterno,
            @Size(max = 120) String nombrePagador,
            @NotNull(message = "El código de seguridad es obligatorio.")
            @Pattern(regexp = "\\d{3}", message = "El código de seguridad tiene 3 dígitos.") String codigoSeguridad,
            @NotNull(message = "El monto es obligatorio.") @Positive(message = "El monto debe ser mayor que cero.") BigDecimal monto,
            @NotNull(message = "La fecha es obligatoria.") Instant fecha) {
    }

    public record IngestaResponse(Long id, boolean duplicado) {
    }
}
