package com.mrtabito.mipaguitov1.trabajadores.web;

import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.compartido.web.CambioActivoRequest;
import com.mrtabito.mipaguitov1.trabajadores.aplicacion.TrabajadorService;
import com.mrtabito.mipaguitov1.trabajadores.web.TrabajadoresDtos.CrearTrabajadorRequest;
import com.mrtabito.mipaguitov1.trabajadores.web.TrabajadoresDtos.CambiarContrasenaRequest;
import com.mrtabito.mipaguitov1.trabajadores.web.TrabajadoresDtos.EditarTrabajadorRequest;
import com.mrtabito.mipaguitov1.trabajadores.web.TrabajadoresDtos.ListaTrabajadoresResponse;
import com.mrtabito.mipaguitov1.trabajadores.web.TrabajadoresDtos.TrabajadorResponse;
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

@RestController
@RequestMapping("/trabajadores")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or hasRole('TITULAR')")
@Tag(name = "Trabajadores")
public class TrabajadoresController {

    private final TrabajadorService trabajadores;

    @GetMapping
    @Operation(summary = "Listar mis trabajadores y el cupo de mi plan")
    public ListaTrabajadoresResponse listar(@AuthenticationPrincipal UsuarioActual titular) {
        return trabajadores.listar(titular);
    }

    @PostMapping
    @Operation(summary = "Crear un trabajador")
    public ResponseEntity<TrabajadorResponse> crear(@AuthenticationPrincipal UsuarioActual titular,
                                                    @Valid @RequestBody CrearTrabajadorRequest solicitud) {
        TrabajadorResponse creado = trabajadores.crear(titular, solicitud);
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/trabajadores/" + creado.id()))
                .body(creado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar un trabajador")
    public TrabajadorResponse editar(@AuthenticationPrincipal UsuarioActual titular, @PathVariable Long id,
                                     @Valid @RequestBody EditarTrabajadorRequest solicitud) {
        return trabajadores.editar(titular, id, solicitud);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Activar o desactivar un trabajador")
    public TrabajadorResponse cambiarEstado(@AuthenticationPrincipal UsuarioActual titular, @PathVariable Long id,
                                            @Valid @RequestBody CambioActivoRequest solicitud) {
        return trabajadores.cambiarEstado(titular, id, solicitud.activo());
    }

    @PatchMapping("/{id}/contrasena")
    @Operation(summary = "Cambiar contraseña de un trabajador")
    public ResponseEntity<Void> cambiarContrasena(@AuthenticationPrincipal UsuarioActual titular, @PathVariable Long id,
                                                  @Valid @RequestBody CambiarContrasenaRequest solicitud) {
        trabajadores.cambiarContrasena(titular, id, solicitud.contrasena());
        return ResponseEntity.noContent().build();
    }
}
