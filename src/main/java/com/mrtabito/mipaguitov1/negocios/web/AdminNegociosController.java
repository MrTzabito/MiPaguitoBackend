package com.mrtabito.mipaguitov1.negocios.web;

import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.compartido.web.CambioActivoRequest;
import com.mrtabito.mipaguitov1.negocios.aplicacion.NegocioService;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.ActualizarNegocioRequest;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.CambiarContrasenaTitularRequest;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.CrearNegocioRequest;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.ResumenNegocio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/negocios")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administración - Negocios")
public class AdminNegociosController {

    private final NegocioService negocios;

    @GetMapping
    @Operation(summary = "Listar negocios")
    public List<ResumenNegocio> listar() {
        return negocios.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver un negocio")
    public ResumenNegocio obtener(@PathVariable Long id) {
        return negocios.obtener(id);
    }

    @PostMapping
    @Operation(summary = "Crear un negocio con su titular y su primera suscripción")
    public ResponseEntity<ResumenNegocio> crear(@AuthenticationPrincipal UsuarioActual admin,
                                                @Valid @RequestBody CrearNegocioRequest solicitud) {
        ResumenNegocio creado = negocios.crear(solicitud, admin);
        return ResponseEntity.created(URI.create("/api/negocios/" + creado.id())).body(creado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar un negocio")
    public ResumenNegocio actualizar(@AuthenticationPrincipal UsuarioActual admin, @PathVariable Long id,
                                     @Valid @RequestBody ActualizarNegocioRequest solicitud) {
        return negocios.actualizar(id, solicitud, admin);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Activar o suspender un negocio")
    public ResumenNegocio cambiarEstado(@AuthenticationPrincipal UsuarioActual admin, @PathVariable Long id,
                                        @Valid @RequestBody CambioActivoRequest solicitud) {
        return negocios.cambiarEstado(id, solicitud.activo(), admin);
    }

    @PatchMapping("/{id}/titular/contrasena")
    @Operation(summary = "Cambiar contraseña del titular")
    public ResumenNegocio cambiarContrasenaTitular(@AuthenticationPrincipal UsuarioActual admin, @PathVariable Long id,
                                                   @Valid @RequestBody CambiarContrasenaTitularRequest solicitud) {
        return negocios.cambiarContrasenaTitular(id, solicitud, admin);
    }
}
