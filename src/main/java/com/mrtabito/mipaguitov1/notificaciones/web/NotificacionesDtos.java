package com.mrtabito.mipaguitov1.notificaciones.web;

import java.time.Instant;

public final class NotificacionesDtos {

    private NotificacionesDtos() {
    }

    public record NotificacionResponse(Long id, String tipo, String titulo, String texto, Instant fecha,
                                       boolean leida, Long pagoId) {
    }
}
