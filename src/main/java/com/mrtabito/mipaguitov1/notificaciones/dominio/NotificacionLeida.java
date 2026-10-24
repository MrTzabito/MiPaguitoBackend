package com.mrtabito.mipaguitov1.notificaciones.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

// Qué usuario leyó qué notificación. La clave compuesta evita leerla dos veces
@Entity
@Table(name = "notificaciones_leidas")
@IdClass(NotificacionLeida.Clave.class)
@Getter
@Setter
@NoArgsConstructor
public class NotificacionLeida {

    @Id
    @Column(name = "notificacion_id")
    private Long notificacionId;

    @Id
    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "leida_el", nullable = false)
    private Instant leidaEl = Instant.now();

    public NotificacionLeida(Long notificacionId, Long usuarioId) {
        this.notificacionId = notificacionId;
        this.usuarioId = usuarioId;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class Clave implements java.io.Serializable {

        private Long notificacionId;
        private Long usuarioId;

        public Clave(Long notificacionId, Long usuarioId) {
            this.notificacionId = notificacionId;
            this.usuarioId = usuarioId;
        }

        @Override
        public boolean equals(Object otro) {
            return otro instanceof Clave clave
                    && java.util.Objects.equals(notificacionId, clave.notificacionId)
                    && java.util.Objects.equals(usuarioId, clave.usuarioId);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(notificacionId, usuarioId);
        }
    }
}
