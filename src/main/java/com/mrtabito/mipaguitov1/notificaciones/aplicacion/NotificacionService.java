package com.mrtabito.mipaguitov1.notificaciones.aplicacion;

import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.notificaciones.dominio.Notificacion;
import com.mrtabito.mipaguitov1.notificaciones.dominio.NotificacionLeida;
import com.mrtabito.mipaguitov1.notificaciones.persistencia.NotificacionLeidaRepository;
import com.mrtabito.mipaguitov1.notificaciones.persistencia.NotificacionRepository;
import com.mrtabito.mipaguitov1.notificaciones.web.NotificacionesDtos.NotificacionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// Avisos del titular. "Leída" se guarda por usuario, así cada cuenta del negocio lleva su propio estado
@Service
@RequiredArgsConstructor
public class NotificacionService {

    private final NotificacionRepository notificaciones;
    private final NotificacionLeidaRepository leidas;

    @Transactional(readOnly = true)
    public List<NotificacionResponse> listar(UsuarioActual titular) {
        List<Notificacion> ultimas = notificaciones.findTop50ByNegocioIdOrderByCreadoElDesc(titular.negocioId());
        if (ultimas.isEmpty()) {
            return List.of();
        }
        Set<Long> leidasIds = Set.copyOf(leidas.idsLeidas(titular.id(),
                ultimas.stream().map(Notificacion::getId).toList()));
        return ultimas.stream()
                .map(n -> new NotificacionResponse(n.getId(), n.getTipo().name(), n.getTitulo(), n.getTexto(),
                        n.getCreadoEl(), leidasIds.contains(n.getId()),
                        n.getPago() == null ? null : n.getPago().getId()))
                .toList();
    }

    @Transactional
    public void marcarLeida(UsuarioActual titular, Long id) {
        Notificacion notificacion = notificaciones.findById(id)
                .filter(n -> n.getNegocio().getId().equals(titular.negocioId()))
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Notificación no encontrada."));
        registrarLectura(notificacion.getId(), titular.id());
    }

    @Transactional
    public void marcarTodasLeidas(UsuarioActual titular) {
        Set<Long> yaLeidas = Set.copyOf(leidas.idsLeidas(titular.id(),
                notificaciones.findByNegocioId(titular.negocioId()).stream().map(Notificacion::getId).toList()));
        notificaciones.findByNegocioId(titular.negocioId()).stream()
                .map(Notificacion::getId)
                .filter(id -> !yaLeidas.contains(id))
                .collect(Collectors.toSet())
                .forEach(id -> registrarLectura(id, titular.id()));
    }

    private void registrarLectura(Long notificacionId, Long usuarioId) {
        if (!leidas.existsById(new NotificacionLeida.Clave(notificacionId, usuarioId))) {
            leidas.save(new NotificacionLeida(notificacionId, usuarioId));
        }
    }
}
