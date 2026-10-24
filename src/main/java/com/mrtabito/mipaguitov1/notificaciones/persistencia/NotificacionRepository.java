package com.mrtabito.mipaguitov1.notificaciones.persistencia;

import com.mrtabito.mipaguitov1.notificaciones.dominio.Notificacion;
import com.mrtabito.mipaguitov1.notificaciones.dominio.TipoNotificacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    List<Notificacion> findTop50ByNegocioIdOrderByCreadoElDesc(Long negocioId);

    List<Notificacion> findByNegocioId(Long negocioId);

    boolean existsByNegocioIdAndTipoAndTituloAndCreadoElGreaterThanEqual(Long negocioId, TipoNotificacion tipo,
                                                                         String titulo, Instant desde);
}
