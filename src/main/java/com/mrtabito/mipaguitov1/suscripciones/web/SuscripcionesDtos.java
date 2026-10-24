package com.mrtabito.mipaguitov1.suscripciones.web;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public final class SuscripcionesDtos {

    private SuscripcionesDtos() {
    }

    public record ContratarRequest(
            @NotNull(message = "El negocio es obligatorio.") Long negocioId,
            @NotNull(message = "El plan es obligatorio.") Long planId) {
    }

    public record PlanSuscripcion(Long id, String nombre, BigDecimal precio, int maxTrabajadores) {
    }

    public record SuscripcionResponse(Long id, Long negocioId, PlanSuscripcion plan, Instant inicio, Instant fin,
                                      BigDecimal monto, String registradoPor) {
    }

    public record TitularNegocio(String nombre) {
    }

    public record NegocioResumen(Long id, String nombre, TitularNegocio titular, boolean activo) {
    }

    public record UltimaSuscripcion(Instant inicio, Instant fin) {
    }

    public record PorNegocioResponse(NegocioResumen negocio, PlanSuscripcion plan, UltimaSuscripcion ultima) {
    }
}
