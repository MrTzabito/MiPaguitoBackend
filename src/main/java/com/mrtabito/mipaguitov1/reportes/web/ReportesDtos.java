package com.mrtabito.mipaguitov1.reportes.web;

import java.math.BigDecimal;
import java.util.List;

public final class ReportesDtos {

    private ReportesDtos() {
    }

    public record Indicadores(long titularesActivos, long titularesNuevosMes, long titularesNuevos90Dias,
                              long suscripcionesVigentes, long suscripcionesPorVencer, long suscripcionesVencidas,
                              BigDecimal ingresoPromedioPorTitular, double tasaRenovacion) {
    }

    public record Punto(String etiqueta, Number valor) {
    }

    public record PlanReporte(Long id, String nombre, BigDecimal precio, int maxTrabajadores, long titularesActivos) {
    }

    public record ReporteResponse(Indicadores indicadores, List<Punto> ingresosPorMes, List<Punto> titularesPorPlan,
                                  List<Punto> titularesPorRubro, List<PlanReporte> planes) {
    }
}
