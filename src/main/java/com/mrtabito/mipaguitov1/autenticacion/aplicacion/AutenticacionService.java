package com.mrtabito.mipaguitov1.autenticacion.aplicacion;

import com.mrtabito.mipaguitov1.autenticacion.dominio.RefreshToken;
import com.mrtabito.mipaguitov1.autenticacion.dominio.Usuario;
import com.mrtabito.mipaguitov1.autenticacion.persistencia.RefreshTokenRepository;
import com.mrtabito.mipaguitov1.autenticacion.persistencia.UsuarioRepository;
import com.mrtabito.mipaguitov1.autenticacion.web.AutenticacionDtos.NegocioResponse;
import com.mrtabito.mipaguitov1.autenticacion.web.AutenticacionDtos.SesionResponse;
import com.mrtabito.mipaguitov1.autenticacion.web.AutenticacionDtos.UsuarioResponse;
import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.compartido.seguridad.JwtService;
import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.compartido.util.Criptografia;
import com.mrtabito.mipaguitov1.negocios.aplicacion.AccesoNegocioService;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

// Sesiones con access token corto y refresh token rotado. Un refresh ya usado revoca toda su familia
@Service
@RequiredArgsConstructor
public class AutenticacionService {


    private final UsuarioRepository usuarios;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder codificador;
    private final JwtService jwt;
    private final AccesoNegocioService acceso;
    private final Clock reloj;

    @Value("${mipaguito.refresh.dias}")
    private int diasRefresh;

    // La sesión va al cuerpo de la respuesta; el refresh viaja aparte, en la cookie HttpOnly
    public record Resultado(SesionResponse sesion, String refresh) {
    }

    @Transactional
    public Resultado login(String identificador, String contrasena, String agente) {
        Usuario usuario = usuarios.findByIdentificador(identificador)
                .filter(encontrado -> codificador.matches(contrasena, encontrado.getContrasenaHash()))
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Usuario o contraseña incorrectos."));
        if (!usuario.isActivo()) {
            throw new ErrorNegocio(HttpStatus.FORBIDDEN, "usuario_inactivo", "Tu cuenta está desactivada.");
        }
        usuario.setUltimoAcceso(Instant.now(reloj));
        return emitirSesion(usuario, agente, UUID.randomUUID().toString());
    }

    // noRollbackFor: la revocación de la familia debe quedar guardada aunque la respuesta sea 401
    @Transactional(noRollbackFor = ErrorNegocio.class)
    public Resultado refrescar(String refreshPlano, String agente) {
        Instant ahora = Instant.now(reloj);
        RefreshToken token = Optional.ofNullable(refreshPlano)
                .flatMap(valor -> refreshTokens.findByTokenHash(Criptografia.sha256(valor)))
                .orElseThrow(() -> sesionInvalida());
        if (token.getUsadoEl() != null) {
            refreshTokens.revocarFamilia(token.getFamilia(), ahora);
            throw sesionInvalida();
        }
        if (token.getRevocadoEl() != null || token.getExpiraEl().isBefore(ahora)) {
            throw sesionInvalida();
        }
        token.setUsadoEl(ahora);
        Usuario usuario = token.getUsuario();
        if (!usuario.isActivo()) {
            throw new ErrorNegocio(HttpStatus.FORBIDDEN, "usuario_inactivo", "Tu cuenta está desactivada.");
        }
        return emitirSesion(usuario, agente, token.getFamilia());
    }

    @Transactional
    public void cerrarSesion(String refreshPlano) {
        if (refreshPlano == null) {
            return;
        }
        refreshTokens.findByTokenHash(Criptografia.sha256(refreshPlano))
                .ifPresent(token -> token.setRevocadoEl(Instant.now(reloj)));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse yo(UsuarioActual actual) {
        return respuestaUsuario(buscar(actual.id()));
    }

    @Transactional
    public void cambiarContrasena(UsuarioActual actual, String contrasenaActual, String contrasenaNueva) {
        Usuario usuario = buscar(actual.id());
        if (!codificador.matches(contrasenaActual, usuario.getContrasenaHash())) {
            throw new ErrorNegocio(HttpStatus.UNPROCESSABLE_ENTITY, "La contraseña actual no coincide.");
        }
        usuario.setContrasenaHash(codificador.encode(contrasenaNueva));
    }


    private Resultado emitirSesion(Usuario usuario, String agente, String familia) {
        String refresh = Criptografia.tokenAleatorio(32);
        RefreshToken token = new RefreshToken();
        token.setUsuario(usuario);
        token.setTokenHash(Criptografia.sha256(refresh));
        token.setFamilia(familia);
        token.setExpiraEl(Instant.now(reloj).plus(Duration.ofDays(diasRefresh)));
        token.setAgente(agente == null ? null : agente.substring(0, Math.min(agente.length(), 200)));
        refreshTokens.save(token);

        Long negocioId = usuario.getNegocio() == null ? null : usuario.getNegocio().getId();
        String accessToken = jwt.emitirAcceso(usuario.getId(), usuario.getRol(), negocioId);
        var sesion = new SesionResponse(accessToken, "bearer", jwt.duracionAccesoSegundos(), respuestaUsuario(usuario));
        return new Resultado(sesion, refresh);
    }

    private UsuarioResponse respuestaUsuario(Usuario usuario) {
        NegocioResponse negocio = null;
        if (usuario.getNegocio() != null) {
            Long negocioId = usuario.getNegocio().getId();
            negocio = new NegocioResponse(negocioId, usuario.getNegocio().getNombre(),
                    acceso.estadoDe(usuario).valor(), acceso.venceEl(negocioId));
        }
        return new UsuarioResponse(usuario.getId(), usuario.getNombre(), usuario.getRol().name(),
                usuario.getIdentificador(), negocio);
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Sesión inválida. Inicia sesión de nuevo."));
    }

    private static ErrorNegocio sesionInvalida() {
        return new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Tu sesión venció. Inicia sesión de nuevo.");
    }
}
