package com.mrtabito.mipaguitov1.pagos.web;

import java.math.BigDecimal;
import java.time.Instant;

public final class PagosDtos {

    private PagosDtos() {
    }

    public record ValidacionPago(String validadoPor, Instant validadoEl) {
    }

    public record PagoResponse(Long id, String nombrePagador, String codigoSeguridad, BigDecimal monto,
                               Instant fecha, ValidacionPago validacion) {
    }
}
