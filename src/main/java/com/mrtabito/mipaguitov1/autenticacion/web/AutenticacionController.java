package com.mrtabito.mipaguitov1.autenticacion.web;

import com.mrtabito.mipaguitov1.autenticacion.aplicacion.AutenticacionService;
import com.mrtabito.mipaguitov1.autenticacion.web.AutenticacionDtos.CambiarContrasenaRequest;
import com.mrtabito.mipaguitov1.autenticacion.web.AutenticacionDtos.LoginRequest;
import com.mrtabito.mipaguitov1.autenticacion.web.AutenticacionDtos.SesionResponse;
import com.mrtabito.mipaguitov1.autenticacion.web.AutenticacionDtos.UsuarioResponse;
import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación")
public class AutenticacionController {

    private static final String COOKIE_REFRESH = "mp_refresh";
    private static final String RUTA_COOKIE = "/api/auth";

    private final AutenticacionService autenticacion;

    @Value("${mipaguito.refresh.dias}")
    private int diasRefresh;

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión")
    public ResponseEntity<SesionResponse> login(@Valid @RequestBody LoginRequest solicitud,
                                                @RequestHeader(value = HttpHeaders.USER_AGENT, required = false)
                                                String agente) {
        return conCookie(autenticacion.login(solicitud.usuario(), solicitud.contrasena(), agente));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar la sesión con la cookie de refresh")
    public ResponseEntity<SesionResponse> refrescar(@CookieValue(name = COOKIE_REFRESH, required = false) String refresh,
                                                    @RequestHeader(value = HttpHeaders.USER_AGENT, required = false)
                                                    String agente) {
        return conCookie(autenticacion.refrescar(refresh, agente));
    }

    @GetMapping("/me")
    @Operation(summary = "Datos de la cuenta y de su negocio")
    public UsuarioResponse yo(@AuthenticationPrincipal UsuarioActual actual) {
        return autenticacion.yo(actual);
    }

    @PostMapping("/logout")
    @Operation(summary = "Cerrar sesión")
    public ResponseEntity<Void> cerrarSesion(@CookieValue(name = COOKIE_REFRESH, required = false) String refresh) {
        autenticacion.cerrarSesion(refresh);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .build();
    }

    @PostMapping("/cambiar-contrasena")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cambiar mi contraseña")
    public void cambiarContrasena(@AuthenticationPrincipal UsuarioActual actual,
                                  @Valid @RequestBody CambiarContrasenaRequest solicitud) {
        autenticacion.cambiarContrasena(actual, solicitud.actual(), solicitud.nueva());
    }

    private ResponseEntity<SesionResponse> conCookie(AutenticacionService.Resultado resultado) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(resultado.refresh(), Duration.ofDays(diasRefresh)).toString())
                .body(resultado.sesion());
    }

    private static ResponseCookie cookie(String valor, Duration vigencia) {
        return ResponseCookie.from(COOKIE_REFRESH, valor)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path(RUTA_COOKIE)
                .maxAge(vigencia)
                .build();
    }
}
