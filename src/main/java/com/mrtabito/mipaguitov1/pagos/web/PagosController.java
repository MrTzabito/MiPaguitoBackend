package com.mrtabito.mipaguitov1.pagos.web;

import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.pagos.aplicacion.PagoService;
import com.mrtabito.mipaguitov1.pagos.web.PagosDtos.PagoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Solo el titular ve las ventas. El trabajador no tiene acceso a esta lista
@RestController
@RequestMapping("/pagos")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or hasRole('TITULAR')")
@Tag(name = "Pagos")
public class PagosController {

    private final PagoService pagos;

    @GetMapping
    @Operation(summary = "Listar pagos del negocio, del más reciente al más antiguo")
    public List<PagoResponse> listar(@AuthenticationPrincipal UsuarioActual titular,
                                     @RequestParam(required = false) String desde,
                                     @RequestParam(required = false) String hasta,
                                     @RequestParam(required = false) String estado,
                                     @RequestParam(required = false) String q,
                                     @RequestParam(required = false) Integer limite) {
        return pagos.listar(titular, desde, hasta, estado, q, limite);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver un pago")
    public PagoResponse obtener(@AuthenticationPrincipal UsuarioActual titular, @PathVariable Long id) {
        return pagos.obtener(titular, id);
    }
}
