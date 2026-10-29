package com.mrtabito.mipaguitov1.trabajadores.aplicacion;

import com.mrtabito.mipaguitov1.autenticacion.dominio.Rol;
import com.mrtabito.mipaguitov1.autenticacion.dominio.Usuario;
import com.mrtabito.mipaguitov1.autenticacion.persistencia.RefreshTokenRepository;
import com.mrtabito.mipaguitov1.autenticacion.persistencia.UsuarioRepository;
import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.negocios.dominio.Negocio;
import com.mrtabito.mipaguitov1.negocios.persistencia.NegocioRepository;
import com.mrtabito.mipaguitov1.planes.dominio.Plan;
import com.mrtabito.mipaguitov1.suscripciones.dominio.Suscripcion;
import com.mrtabito.mipaguitov1.suscripciones.persistencia.SuscripcionRepository;
import com.mrtabito.mipaguitov1.trabajadores.web.TrabajadoresDtos.CupoResponse;
import com.mrtabito.mipaguitov1.trabajadores.web.TrabajadoresDtos.CrearTrabajadorRequest;
import com.mrtabito.mipaguitov1.trabajadores.web.TrabajadoresDtos.EditarTrabajadorRequest;
import com.mrtabito.mipaguitov1.trabajadores.web.TrabajadoresDtos.ListaTrabajadoresResponse;
import com.mrtabito.mipaguitov1.trabajadores.web.TrabajadoresDtos.TrabajadorResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

// Trabajadores del titular. Nunca superan el máximo de trabajadores activos de su plan
@Service
@RequiredArgsConstructor
public class TrabajadorService {

    private final UsuarioRepository usuarios;
    private final NegocioRepository negocios;
    private final SuscripcionRepository suscripciones;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder codificador;
    private final Clock reloj;

    @Transactional(readOnly = true)
    public ListaTrabajadoresResponse listar(UsuarioActual titular) {
        List<TrabajadorResponse> trabajadores = usuarios
                .findByNegocioIdAndRolOrderByNombreAsc(titular.negocioId(), Rol.trabajador).stream()
                .map(TrabajadorService::respuesta)
                .toList();
        Optional<Plan> plan = planVigente(titular.negocioId());
        CupoResponse cupo = new CupoResponse(plan.map(Plan::getMaxTrabajadores).orElse(0),
                plan.map(Plan::getNombre).orElse(null));
        return new ListaTrabajadoresResponse(trabajadores, cupo);
    }

    @Transactional
    public TrabajadorResponse crear(UsuarioActual titular, CrearTrabajadorRequest solicitud) {
        Negocio negocio = negocio(titular);
        Plan plan = planVigente(negocio.getId())
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.CONFLICT, "limite_trabajadores",
                        "No tienes una suscripción vigente para agregar trabajadores."));
        if (usuarios.existsByIdentificador(solicitud.usuario())) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "usuario_duplicado", "Ese usuario ya existe. Elige otro.");
        }
        verificarCupo(negocio.getId(), plan);

        Usuario trabajador = new Usuario();
        trabajador.setNegocio(negocio);
        trabajador.setRol(Rol.trabajador);
        trabajador.setNombre(solicitud.nombre());
        trabajador.setIdentificador(solicitud.usuario());
        trabajador.setTelefono(solicitud.telefono());
        trabajador.setContrasenaHash(codificador.encode(solicitud.claveTemporal()));
        usuarios.save(trabajador);
        return respuesta(trabajador);
    }

    @Transactional
    public TrabajadorResponse editar(UsuarioActual titular, Long id, EditarTrabajadorRequest solicitud) {
        Usuario trabajador = buscar(titular, id);
        if (!trabajador.getIdentificador().equals(solicitud.usuario())
                && usuarios.existsByIdentificador(solicitud.usuario())) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "usuario_duplicado", "Ese usuario ya existe. Elige otro.");
        }
        trabajador.setNombre(solicitud.nombre());
        trabajador.setTelefono(solicitud.telefono());
        trabajador.setIdentificador(solicitud.usuario());
        return respuesta(trabajador);
    }

    @Transactional
    public TrabajadorResponse cambiarEstado(UsuarioActual titular, Long id, boolean activo) {
        Usuario trabajador = buscar(titular, id);
        if (activo && !trabajador.isActivo()) {
            Plan plan = planVigente(titular.negocioId())
                    .orElseThrow(() -> new ErrorNegocio(HttpStatus.CONFLICT, "limite_trabajadores",
                            "No tienes una suscripción vigente para reactivar trabajadores."));
            verificarCupo(titular.negocioId(), plan);
        }
        trabajador.setActivo(activo);
        if (!activo) {
            refreshTokens.revocarDeUsuario(trabajador.getId(), Instant.now(reloj));
        }
        return respuesta(trabajador);
    }

    @Transactional
    public void cambiarContrasena(UsuarioActual titular, Long id, String nuevaContrasena) {
        Usuario trabajador = buscar(titular, id);
        trabajador.setContrasenaHash(codificador.encode(nuevaContrasena));
        refreshTokens.revocarDeUsuario(trabajador.getId(), Instant.now(reloj));
    }

    private void verificarCupo(Long negocioId, Plan plan) {
        long activos = usuarios.countByNegocioIdAndRolAndActivoTrue(negocioId, Rol.trabajador);
        if (activos >= plan.getMaxTrabajadores()) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "limite_trabajadores",
                    "Tu plan " + plan.getNombre() + " permite " + plan.getMaxTrabajadores() + " trabajadores activos.");
        }
    }

    private Optional<Plan> planVigente(Long negocioId) {
        return suscripciones.findFirstByNegocioIdOrderByFinDesc(negocioId).map(Suscripcion::getPlan);
    }

    private Negocio negocio(UsuarioActual titular) {
        return negocios.findById(titular.negocioId())
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Negocio no encontrado."));
    }

    private Usuario buscar(UsuarioActual titular, Long id) {
        return usuarios.findByIdAndNegocioIdAndRol(id, titular.negocioId(), Rol.trabajador)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Trabajador no encontrado."));
    }

    private static TrabajadorResponse respuesta(Usuario trabajador) {
        return new TrabajadorResponse(trabajador.getId(), trabajador.getNombre(), trabajador.getTelefono(),
                trabajador.getIdentificador(), trabajador.isActivo(), trabajador.getUltimoAcceso());
    }
}
