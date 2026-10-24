package com.mrtabito.mipaguitov1.suscripciones.web;

import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.suscripciones.aplicacion.SuscripcionService;
import com.mrtabito.mipaguitov1.suscripciones.web.SuscripcionesDtos.ContratarRequest;
import com.mrtabito.mipaguitov1.suscripciones.web.SuscripcionesDtos.PorNegocioResponse;
import com.mrtabito.mipaguitov1.suscripciones.web.SuscripcionesDtos.SuscripcionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/suscripciones")
@RequiredArgsConstructor
@Tag(name = "Suscripciones")
public class SuscripcionesController {

    private final SuscripcionService suscripciones;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Historial de suscripciones de un negocio")
    public List<SuscripcionResponse> porNegocio(@RequestParam("negocio_id") Long negocioId) {
        return suscripciones.porNegocio(negocioId);
    }

    @GetMapping("/por-negocio")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Última suscripción de cada negocio")
    public List<PorNegocioResponse> resumenPorNegocio() {
        return suscripciones.resumenPorNegocio();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Contratar, renovar o cambiar el plan de un negocio")
    public ResponseEntity<SuscripcionResponse> contratar(@AuthenticationPrincipal UsuarioActual admin,
                                                         @Valid @RequestBody ContratarRequest solicitud) {
        SuscripcionResponse creada = suscripciones.contratar(solicitud.negocioId(), solicitud.planId(), admin);
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/suscripciones/" + creada.id()))
                .body(creada);
    }

    @GetMapping("/mias")
    @PreAuthorize("hasRole('TITULAR')")
    @Operation(summary = "Mis suscripciones")
    public List<SuscripcionResponse> mias(@AuthenticationPrincipal UsuarioActual actual) {
        return suscripciones.mias(actual);
    }
}
