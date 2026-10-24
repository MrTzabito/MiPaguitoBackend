package com.mrtabito.mipaguitov1.compartido.seguridad;

import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.negocios.aplicacion.AccesoNegocioService;
import com.mrtabito.mipaguitov1.negocios.aplicacion.EstadoAcceso;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

// Lee el token Bearer y revisa la cuenta y el acceso del negocio en cada petición.
// Si algo falla no autentica: la cadena responde con el motivo, pero las rutas públicas siguen funcionando
public class FiltroAutenticacion extends OncePerRequestFilter {

    public static final String ATRIBUTO_ERROR = "errorAutenticacion";

    private static final String PREFIJO = "Bearer ";

    // Con el negocio suspendido o vencido, el titular y sus trabajadores solo llegan a estas rutas
    private static final List<String> RUTAS_SIN_ACCESO_COMPLETO =
            List.of("/auth/", "/negocios/mio", "/suscripciones/mias", "/notificaciones");

    private final JwtService jwt;
    private final AccesoNegocioService acceso;

    public FiltroAutenticacion(JwtService jwt, AccesoNegocioService acceso) {
        this.jwt = jwt;
        this.acceso = acceso;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain cadena)
            throws ServletException, IOException {
        String cabecera = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecera != null && cabecera.startsWith(PREFIJO)) {
            autenticar(request, cabecera.substring(PREFIJO.length()));
        }
        cadena.doFilter(request, response);
    }

    private void autenticar(HttpServletRequest request, String token) {
        try {
            Long usuarioId = jwt.leerAcceso(token);
            AccesoNegocioService.Sesion sesion = acceso.cargar(usuarioId).orElseThrow(() ->
                    new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Sesión inválida. Inicia sesión de nuevo."));
            if (!sesion.activo()) {
                throw new ErrorNegocio(HttpStatus.FORBIDDEN, "usuario_inactivo", "Tu cuenta está desactivada.");
            }
            if (sesion.estado() != EstadoAcceso.ACTIVO && !rutaPermitida(request)) {
                throw new ErrorNegocio(HttpStatus.FORBIDDEN, sesion.estado().valor(), sesion.estado().mensaje());
            }
            var actual = new UsuarioActual(sesion.id(), sesion.rol(), sesion.negocioId());
            var autoridad = new SimpleGrantedAuthority("ROLE_" + sesion.rol().name().toUpperCase(Locale.ROOT));
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(actual, null, List.of(autoridad)));
        } catch (JwtException | IllegalArgumentException error) {
            rechazar(request, new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Token inválido o expirado. Inicia sesión de nuevo."));
        } catch (ErrorNegocio error) {
            rechazar(request, error);
        }
    }

    private void rechazar(HttpServletRequest request, ErrorNegocio error) {
        SecurityContextHolder.clearContext();
        request.setAttribute(ATRIBUTO_ERROR, error);
    }

    private static boolean rutaPermitida(HttpServletRequest request) {
        String ruta = request.getServletPath();
        return RUTAS_SIN_ACCESO_COMPLETO.stream().anyMatch(ruta::startsWith);
    }
}
