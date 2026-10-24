package com.mrtabito.mipaguitov1.reportes.web;

import com.mrtabito.mipaguitov1.reportes.aplicacion.ReporteService;
import com.mrtabito.mipaguitov1.reportes.web.ReportesDtos.ReporteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reportes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administración - Reportes")
public class ReportesController {

    private final ReporteService reportes;

    @GetMapping("/plataforma")
    @Operation(summary = "Indicadores y series del panel del admin")
    public ReporteResponse plataforma(@RequestParam(defaultValue = "6") int meses) {
        return reportes.plataforma(meses);
    }
}
