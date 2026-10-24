package com.mrtabito.mipaguitov1.auditoria.web;

import com.mrtabito.mipaguitov1.auditoria.aplicacion.AuditoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/auditoria")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administración - Auditoría")
public class AuditoriaController {

    private final AuditoriaService auditoria;

    public record RegistroResponse(Long id, String usuario, String accion, String detalle, Instant fecha,
                                   String tipo) {
    }

    @GetMapping
    @Operation(summary = "Últimas acciones registradas")
    public List<RegistroResponse> listar(@RequestParam(defaultValue = "50") int limite) {
        return auditoria.ultimas(Math.min(Math.max(limite, 1), 500)).stream()
                .map(registro -> new RegistroResponse(registro.getId(), registro.getUsuarioNombre(),
                        registro.getAccion(), registro.getDetalle(), registro.getCreadoEl(),
                        registro.getTipo().name()))
                .toList();
    }
}
