package com.mrtabito.mipaguitov1.negocios.aplicacion;

import com.mrtabito.mipaguitov1.auditoria.aplicacion.AuditoriaService;
import com.mrtabito.mipaguitov1.auditoria.dominio.TipoAuditoria;
import com.mrtabito.mipaguitov1.autenticacion.aplicacion.CorreoService;
import com.mrtabito.mipaguitov1.autenticacion.dominio.Rol;
import com.mrtabito.mipaguitov1.autenticacion.dominio.Usuario;
import com.mrtabito.mipaguitov1.autenticacion.persistencia.RefreshTokenRepository;
import com.mrtabito.mipaguitov1.autenticacion.persistencia.UsuarioRepository;
import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.compartido.util.Criptografia;
import com.mrtabito.mipaguitov1.compartido.util.FechasLima;
import com.mrtabito.mipaguitov1.dispositivos.persistencia.DispositivoRepository;
import com.mrtabito.mipaguitov1.negocios.dominio.Negocio;
import com.mrtabito.mipaguitov1.negocios.persistencia.NegocioRepository;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.ActualizarMiNegocioRequest;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.ActualizarNegocioRequest;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.CambiarContrasenaTitularRequest;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.CrearNegocioRequest;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.CuentaYape;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.MiNegocioResponse;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.PlanResumen;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.ResumenNegocio;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.SuscripcionResumen;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.TitularRequest;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.TitularResumen;
import com.mrtabito.mipaguitov1.planes.dominio.Plan;
import com.mrtabito.mipaguitov1.planes.persistencia.PlanRepository;
import com.mrtabito.mipaguitov1.suscripciones.dominio.Suscripcion;
import com.mrtabito.mipaguitov1.suscripciones.persistencia.SuscripcionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class NegocioService {

    private final NegocioRepository negocios;
    private final UsuarioRepository usuarios;
    private final PlanRepository planes;
    private final SuscripcionRepository suscripciones;
    private final DispositivoRepository dispositivos;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder codificador;
    private final CorreoService correo;
    private final AuditoriaService auditoria;
    private final Clock reloj;

    @Transactional(readOnly = true)
    public List<ResumenNegocio> listar() {
        return negocios.findAll(Sort.by("creadoEl").descending()).stream().map(this::resumen).toList();
    }

    @Transactional(readOnly = true)
    public ResumenNegocio obtener(Long id) {
        return resumen(buscar(id));
    }

    @Transactional
    public ResumenNegocio crear(CrearNegocioRequest solicitud, UsuarioActual admin) {
        validarRuc(solicitud.ruc(), null);
        Plan plan = planes.findById(solicitud.planId()).filter(Plan::isActivo)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNPROCESSABLE_ENTITY, "El plan no existe o está inactivo."));
        TitularRequest titular = solicitud.titular();
        if (usuarios.existsByIdentificador(titular.email())) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "usuario_duplicado", "Ya existe una cuenta con ese correo.");
        }

        Negocio negocio = new Negocio();
        aplicarDatos(negocio, solicitud.nombre(), solicitud.rubro(), solicitud.distrito(), solicitud.direccion(),
                solicitud.ruc(), titular.nombre(), titular.telefono(), titular.email());
        negocios.save(negocio);

        Usuario cuentaTitular = new Usuario();
        cuentaTitular.setNegocio(negocio);
        cuentaTitular.setRol(Rol.titular);
        cuentaTitular.setNombre(titular.nombre());
        cuentaTitular.setIdentificador(titular.email());
        cuentaTitular.setTelefono(titular.telefono());
        cuentaTitular.setContrasenaHash(codificador.encode(Criptografia.tokenAleatorio(12)));
        usuarios.save(cuentaTitular);

        Usuario registrador = usuarioDe(admin);
        suscripciones.save(Suscripcion.contratar(negocio, plan, Optional.empty(), FechasLima.hoy(reloj), registrador));
        correo.enviarContrasenaTemporal(titular.email(), titular.nombre());
        auditoria.registrar(registrador, "Creó negocio", negocio.getNombre(), TipoAuditoria.crear);
        return resumen(negocio);
    }

    @Transactional
    public ResumenNegocio actualizar(Long id, ActualizarNegocioRequest solicitud, UsuarioActual admin) {
        Negocio negocio = buscar(id);
        validarRuc(solicitud.ruc(), id);
        TitularRequest titular = solicitud.titular();
        aplicarDatos(negocio, solicitud.nombre(), solicitud.rubro(), solicitud.distrito(), solicitud.direccion(),
                solicitud.ruc(), titular.nombre(), titular.telefono(), titular.email());
        auditoria.registrar(usuarioDe(admin), "Editó negocio", negocio.getNombre(), TipoAuditoria.editar);
        return resumen(negocio);
    }

    @Transactional
    public ResumenNegocio cambiarEstado(Long id, boolean activo, UsuarioActual admin) {
        Negocio negocio = buscar(id);
        negocio.setActivo(activo);
        if (!activo) {
            Instant ahora = Instant.now(reloj);
            usuarios.findByNegocioId(id).forEach(usuario -> refreshTokens.revocarDeUsuario(usuario.getId(), ahora));
        }
        Usuario registrador = usuarioDe(admin);
        auditoria.registrar(registrador, activo ? "Activó negocio" : "Desactivó negocio", negocio.getNombre(),
                activo ? TipoAuditoria.activar : TipoAuditoria.desactivar);
        return resumen(negocio);
    }

    @Transactional(readOnly = true)
    public MiNegocioResponse miNegocio(UsuarioActual actual) {
        Negocio negocio = buscar(actual.negocioId());
        CuentaYape cuenta = dispositivos.findFirstByNegocioIdAndActivoTrueOrderByCreadoElDesc(negocio.getId())
                .map(dispositivo -> new CuentaYape(dispositivo.getCelularEnmascarado(),
                        dispositivo.getTitularCuenta(), true))
                .orElse(null);
        return new MiNegocioResponse(negocio.getId(), negocio.getNombre(), negocio.getRubro(), negocio.getDistrito(),
                negocio.getDireccion(), negocio.getRuc(), negocio.getTitularTelefono(), cuenta);
    }

    @Transactional
    public MiNegocioResponse actualizarMiNegocio(UsuarioActual actual, ActualizarMiNegocioRequest solicitud) {
        Negocio negocio = buscar(actual.negocioId());
        validarRuc(solicitud.ruc(), negocio.getId());
        aplicarDatos(negocio, solicitud.nombre(), solicitud.rubro(), solicitud.distrito(), solicitud.direccion(),
                solicitud.ruc(), negocio.getTitularNombre(), solicitud.telefono(), negocio.getTitularEmail());
        return miNegocio(actual);
    }

    @Transactional
    public ResumenNegocio cambiarContrasenaTitular(Long idNegocio, CambiarContrasenaTitularRequest solicitud, UsuarioActual admin) {
        Negocio negocio = buscar(idNegocio);
        Usuario titular = usuarios.findByNegocioIdAndRol(idNegocio, Rol.titular)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Titular no encontrado."));
        titular.setContrasenaHash(codificador.encode(solicitud.contrasena()));
        usuarios.save(titular);
        auditoria.registrar(usuarioDe(admin), "Cambió contraseña del titular", negocio.getNombre(), TipoAuditoria.editar);
        return resumen(negocio);
    }

    Negocio buscar(Long id) {
        return negocios.findById(id)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Negocio no encontrado."));
    }

    private void validarRuc(String ruc, Long idActual) {
        boolean repetido = idActual == null
                ? negocios.existsByRuc(ruc)
                : negocios.existsByRucAndIdNot(ruc, idActual);
        if (repetido) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "ruc_duplicado", "Ya existe un negocio con ese RUC.");
        }
    }

    private Usuario usuarioDe(UsuarioActual actual) {
        return usuarios.findById(actual.id())
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Sesión inválida. Inicia sesión de nuevo."));
    }

    private static void aplicarDatos(Negocio negocio, String nombre, String rubro, String distrito, String direccion,
                                     String ruc, String titularNombre, String titularTelefono, String titularEmail) {
        negocio.setNombre(nombre);
        negocio.setRubro(rubro);
        negocio.setDistrito(distrito);
        negocio.setDireccion(direccion);
        negocio.setRuc(ruc);
        negocio.setTitularNombre(titularNombre);
        negocio.setTitularTelefono(titularTelefono);
        negocio.setTitularEmail(titularEmail);
    }

    private ResumenNegocio resumen(Negocio negocio) {
        Optional<Suscripcion> ultima = suscripciones.findFirstByNegocioIdOrderByFinDesc(negocio.getId());
        PlanResumen plan = ultima.map(s -> new PlanResumen(s.getPlan().getId(), s.getPlan().getNombre(),
                s.getPlan().getPrecio(), s.getPlan().getMaxTrabajadores())).orElse(null);
        SuscripcionResumen ultimaSuscripcion = ultima.map(s -> new SuscripcionResumen(
                FechasLima.inicioDelDia(s.getInicio(), reloj), FechasLima.inicioDelDia(s.getFin(), reloj)))
                .orElse(null);
        long trabajadoresActivos = usuarios.countByNegocioIdAndRolAndActivoTrue(negocio.getId(), Rol.trabajador);
        return new ResumenNegocio(negocio.getId(), negocio.getNombre(), negocio.getRubro(), negocio.getDistrito(),
                negocio.getDireccion(), negocio.getRuc(),
                new TitularResumen(negocio.getTitularNombre(), negocio.getTitularTelefono(), negocio.getTitularEmail()),
                negocio.isActivo(), negocio.getCreadoEl(), plan, ultimaSuscripcion, trabajadoresActivos);
    }
}
