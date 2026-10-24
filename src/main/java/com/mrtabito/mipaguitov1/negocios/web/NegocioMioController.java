package com.mrtabito.mipaguitov1.negocios.web;

import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.negocios.aplicacion.NegocioService;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.ActualizarMiNegocioRequest;
import com.mrtabito.mipaguitov1.negocios.web.NegociosDtos.MiNegocioResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/negocios/mio")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or hasRole('TITULAR')")
@Tag(name = "Mi negocio")
public class NegocioMioController {

    private final NegocioService negocios;

    @GetMapping
    @Operation(summary = "Datos de mi negocio y cuenta Yape conectada")
    public MiNegocioResponse ver(@AuthenticationPrincipal UsuarioActual actual) {
        return negocios.miNegocio(actual);
    }

    @PutMapping
    @Operation(summary = "Editar mi negocio")
    public MiNegocioResponse actualizar(@AuthenticationPrincipal UsuarioActual actual,
                                        @Valid @RequestBody ActualizarMiNegocioRequest solicitud) {
        return negocios.actualizarMiNegocio(actual, solicitud);
    }
}
