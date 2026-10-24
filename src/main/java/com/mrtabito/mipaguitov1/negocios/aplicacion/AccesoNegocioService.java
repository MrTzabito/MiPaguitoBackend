package com.mrtabito.mipaguitov1.negocios.aplicacion;

import com.mrtabito.mipaguitov1.autenticacion.dominio.Rol;
import com.mrtabito.mipaguitov1.autenticacion.dominio.Usuario;
import com.mrtabito.mipaguitov1.autenticacion.persistencia.UsuarioRepository;
import com.mrtabito.mipaguitov1.compartido.util.FechasLima;
import com.mrtabito.mipaguitov1.configuracion.dominio.Configuracion;
import com.mrtabito.mipaguitov1.configuracion.persistencia.ConfiguracionRepository;
import com.mrtabito.mipaguitov1.negocios.dominio.Negocio;
import com.mrtabito.mipaguitov1.suscripciones.dominio.Suscripcion;
import com.mrtabito.mipaguitov1.suscripciones.persistencia.SuscripcionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

// Regla de acceso del negocio. Se revisa en cada petición de titular o trabajador, así que un vencimiento corta el acceso al instante
@Service
@RequiredArgsConstructor
public class AccesoNegocioService {

    private final UsuarioRepository usuarios;
    private final SuscripcionRepository suscripciones;
    private final ConfiguracionRepository configuraciones;
    private final Clock reloj;

    // Sesión ya resuelta para el filtro: no lleva entidades JPA, así que puede usarse fuera de una transacción
    public record Sesion(Long id, Rol rol, Long negocioId, boolean activo, EstadoAcceso estado) {
    }

    @Transactional(readOnly = true)
    public Optional<Sesion> cargar(Long usuarioId) {
        return usuarios.findById(usuarioId).map(usuario ->
                new Sesion(usuario.getId(), usuario.getRol(),
                        usuario.getNegocio() == null ? null : usuario.getNegocio().getId(),
                        usuario.isActivo(), estadoDe(usuario)));
    }

    @Transactional(readOnly = true)
    public EstadoAcceso estadoDe(Usuario usuario) {
        if (usuario.getRol() == Rol.admin) {
            return EstadoAcceso.ACTIVO;
        }
        return estadoDeNegocio(usuario.getNegocio());
    }

    @Transactional(readOnly = true)
    public EstadoAcceso estadoDeNegocio(Negocio negocio) {
        if (!negocio.isActivo()) {
            return EstadoAcceso.CUENTA_SUSPENDIDA;
        }
        int gracia = configuraciones.findById(Configuracion.ID_UNICO).map(Configuracion::getDiasGracia).orElse(0);
        LocalDate hoy = FechasLima.hoy(reloj);
        boolean vigente = suscripciones.findFirstByNegocioIdOrderByFinDesc(negocio.getId())
                .map(ultima -> !ultima.getFin().plusDays(gracia).isBefore(hoy))
                .orElse(false);
        return vigente ? EstadoAcceso.ACTIVO : EstadoAcceso.SUSCRIPCION_VENCIDA;
    }

    // Fecha en que vence la última suscripción, a medianoche de Lima; null si nunca tuvo una
    @Transactional(readOnly = true)
    public Instant venceEl(Long negocioId) {
        return suscripciones.findFirstByNegocioIdOrderByFinDesc(negocioId)
                .map(Suscripcion::getFin)
                .map(fin -> FechasLima.inicioDelDia(fin, reloj))
                .orElse(null);
    }
}
