package com.mrtabito.mipaguitov1.configuracion.web;

import com.mrtabito.mipaguitov1.configuracion.aplicacion.ConfiguracionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/configuracion")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administración - Configuración")
public class ConfiguracionController {

    private final ConfiguracionService configuracion;

    public record Soporte(String correo, String whatsapp) {
    }

    public record Avisos(boolean porVencer, boolean vencida, boolean titularNuevo) {
    }

    public record AdminResumen(String nombre, String email, String cargo) {
    }

    public record ConfiguracionResponse(Soporte soporte, int diasAvisoVencimiento, int diasGracia, Avisos avisos,
                                        List<AdminResumen> administradores) {
    }

    // Todos los campos son opcionales: solo se cambia lo que llega
    public record ActualizarConfiguracionRequest(SoporteCambio soporte, Integer diasAvisoVencimiento,
                                                 AvisosCambio avisos) {
    }

    public record SoporteCambio(String correo, String whatsapp) {
    }

    public record AvisosCambio(Boolean porVencer, Boolean vencida, Boolean titularNuevo) {
    }

    @GetMapping
    @Operation(summary = "Ajustes de la plataforma")
    public ConfiguracionResponse obtener() {
        return configuracion.obtener();
    }

    @PatchMapping
    @Operation(summary = "Cambiar ajustes de la plataforma")
    public ConfiguracionResponse actualizar(@Valid @RequestBody ActualizarConfiguracionRequest cambios) {
        return configuracion.actualizar(cambios);
    }
}
