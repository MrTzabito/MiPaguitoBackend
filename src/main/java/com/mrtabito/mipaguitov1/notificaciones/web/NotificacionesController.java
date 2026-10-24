package com.mrtabito.mipaguitov1.notificaciones.web;

import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.notificaciones.aplicacion.NotificacionService;
import com.mrtabito.mipaguitov1.notificaciones.web.NotificacionesDtos.NotificacionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notificaciones")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or hasRole('TITULAR')")
@Tag(name = "Notificaciones")
public class NotificacionesController {

    private final NotificacionService notificaciones;

    @GetMapping
    @Operation(summary = "Últimas 50 notificaciones del negocio")
    public List<NotificacionResponse> listar(@AuthenticationPrincipal UsuarioActual titular) {
        return notificaciones.listar(titular);
    }

    @PatchMapping("/{id}/leida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Marcar una notificación como leída")
    public void marcarLeida(@AuthenticationPrincipal UsuarioActual titular, @PathVariable Long id) {
        notificaciones.marcarLeida(titular, id);
    }

    @PostMapping("/leer-todas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Marcar todas las notificaciones como leídas")
    public void marcarTodasLeidas(@AuthenticationPrincipal UsuarioActual titular) {
        notificaciones.marcarTodasLeidas(titular);
    }
}
