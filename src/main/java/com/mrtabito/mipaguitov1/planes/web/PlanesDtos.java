package com.mrtabito.mipaguitov1.planes.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public final class PlanesDtos {

    private PlanesDtos() {
    }

    public record PlanRequest(
            @NotBlank(message = "El nombre del plan es obligatorio.") @Size(max = 60) String nombre,
            @NotNull(message = "El precio es obligatorio.") @DecimalMin(value = "0.00", message = "El precio no puede ser negativo.") BigDecimal precio,
            @Min(value = 1, message = "El máximo de trabajadores debe ser al menos 1.") @Max(value = 1000) int maxTrabajadores,
            @Size(max = 255) String descripcion) {
    }

    public record PlanResponse(Long id, String nombre, BigDecimal precio, int maxTrabajadores, int duracionDias,
                               boolean activo, String descripcion, long titularesActivos) {
    }

    public record EstadoPlanRequest(@NotNull(message = "El estado activo es obligatorio.") Boolean activo) {
    }
}
