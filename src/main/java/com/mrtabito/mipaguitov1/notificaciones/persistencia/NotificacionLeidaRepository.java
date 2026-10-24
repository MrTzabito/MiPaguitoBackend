package com.mrtabito.mipaguitov1.notificaciones.persistencia;

import com.mrtabito.mipaguitov1.notificaciones.dominio.NotificacionLeida;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface NotificacionLeidaRepository extends JpaRepository<NotificacionLeida, NotificacionLeida.Clave> {

    @Query("select l.notificacionId from NotificacionLeida l where l.usuarioId = :usuarioId and l.notificacionId in :ids")
    List<Long> idsLeidas(@Param("usuarioId") Long usuarioId, @Param("ids") Collection<Long> ids);
}
