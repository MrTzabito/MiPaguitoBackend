package com.mrtabito.mipaguitov1.dispositivos.web;

import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.dispositivos.aplicacion.DispositivoService;
import com.mrtabito.mipaguitov1.dispositivos.web.DispositivosDtos.CrearDispositivoRequest;
import com.mrtabito.mipaguitov1.dispositivos.web.DispositivosDtos.DispositivoCreado;
import com.mrtabito.mipaguitov1.dispositivos.web.DispositivosDtos.DispositivoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/dispositivos")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or hasRole('TITULAR')")
@Tag(name = "Dispositivos")
public class DispositivosController {

    private final DispositivoService dispositivos;

    @GetMapping
    @Operation(summary = "Listar los celulares vinculados")
    public List<DispositivoResponse> listar(@AuthenticationPrincipal UsuarioActual titular) {
        return dispositivos.listar(titular);
    }

    @PostMapping
    @Operation(summary = "Vincular un celular. El token se muestra una sola vez")
    public ResponseEntity<DispositivoCreado> vincular(@AuthenticationPrincipal UsuarioActual titular,
                                                      @Valid @RequestBody CrearDispositivoRequest solicitud) {
        DispositivoCreado creado = dispositivos.vincular(titular, solicitud);
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/dispositivos/" + creado.id()))
                .body(creado);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Desvincular un celular: deja de poder enviar pagos")
    public void desvincular(@AuthenticationPrincipal UsuarioActual titular, @PathVariable Long id) {
        dispositivos.desvincular(titular, id);
    }
}
