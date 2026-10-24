package com.mrtabito.mipaguitov1.validaciones.web;

import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.validaciones.aplicacion.ValidacionService;
import com.mrtabito.mipaguitov1.validaciones.web.ValidacionesDtos.ResultadoValidacion;
import com.mrtabito.mipaguitov1.validaciones.web.ValidacionesDtos.ValidarRequest;
import com.mrtabito.mipaguitov1.validaciones.web.ValidacionesDtos.Validacion;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/validaciones")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or hasRole('TRABAJADOR')")
@Tag(name = "Validación de pagos")
public class ValidacionesController {

    private final ValidacionService validaciones;

    @PostMapping
    @Operation(summary = "Validar un pago con su código de seguridad")
    public ResultadoValidacion validar(@AuthenticationPrincipal UsuarioActual trabajador,
                                       @Valid @RequestBody ValidarRequest solicitud) {
        return validaciones.validar(trabajador, solicitud.codigoSeguridad(), solicitud.pagoId());
    }

    @GetMapping("/hoy")
    @Operation(summary = "Mis validaciones de hoy")
    public List<Validacion> hoy(@AuthenticationPrincipal UsuarioActual trabajador) {
        return validaciones.hoy(trabajador);
    }

    @GetMapping("/{pagoId}")
    @Operation(summary = "Volver a consultar una de mis validaciones de hoy")
    public Validacion confirmar(@AuthenticationPrincipal UsuarioActual trabajador, @PathVariable Long pagoId) {
        return validaciones.confirmar(trabajador, pagoId);
    }
}
