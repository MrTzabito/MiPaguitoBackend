package com.mrtabito.mipaguitov1.planes.web;

import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.planes.aplicacion.PlanService;
import com.mrtabito.mipaguitov1.planes.web.PlanesDtos.EstadoPlanRequest;
import com.mrtabito.mipaguitov1.planes.web.PlanesDtos.PlanRequest;
import com.mrtabito.mipaguitov1.planes.web.PlanesDtos.PlanResponse;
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
@RequestMapping("/planes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administración - Planes")
public class PlanesController {

    private final PlanService planes;

    @GetMapping
    @Operation(summary = "Listar planes")
    public List<PlanResponse> listar() {
        return planes.listar();
    }

    @PostMapping
    @Operation(summary = "Crear un plan")
    public ResponseEntity<PlanResponse> crear(@AuthenticationPrincipal UsuarioActual admin,
                                              @Valid @RequestBody PlanRequest solicitud) {
        PlanResponse creado = planes.crear(solicitud, admin);
        return ResponseEntity.created(URI.create("/api/planes/" + creado.id())).body(creado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar un plan")
    public PlanResponse actualizar(@AuthenticationPrincipal UsuarioActual admin, @PathVariable Long id,
                                   @Valid @RequestBody PlanRequest solicitud) {
        return planes.actualizar(id, solicitud, admin);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Activar o desactivar un plan")
    public PlanResponse cambiarEstado(@AuthenticationPrincipal UsuarioActual admin, @PathVariable Long id,
                                      @Valid @RequestBody EstadoPlanRequest solicitud) {
        return planes.cambiarEstado(id, solicitud.activo(), admin);
    }
}
