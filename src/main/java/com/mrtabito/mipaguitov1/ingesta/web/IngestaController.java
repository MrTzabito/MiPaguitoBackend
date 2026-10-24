package com.mrtabito.mipaguitov1.ingesta.web;

import com.mrtabito.mipaguitov1.ingesta.aplicacion.IngestaService;
import com.mrtabito.mipaguitov1.ingesta.web.IngestaDtos.IngestaPagoRequest;
import com.mrtabito.mipaguitov1.ingesta.web.IngestaDtos.IngestaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

// Público en Spring Security: la autenticación es el token del dispositivo, validado en el servicio
@RestController
@RequestMapping("/ingesta")
@RequiredArgsConstructor
@Tag(name = "Ingesta de pagos")
public class IngestaController {

    private static final String CABECERA_DISPOSITIVO = "X-Dispositivo-Token";

    private final IngestaService ingesta;

    @PostMapping("/pagos")
    @Operation(summary = "Enviar un Yape recibido desde el celular del dueño")
    public ResponseEntity<IngestaResponse> registrar(
            @RequestHeader(value = CABECERA_DISPOSITIVO, required = false) String token,
            @Valid @RequestBody IngestaPagoRequest solicitud) {
        IngestaResponse resultado = ingesta.registrar(token, solicitud);
        if (resultado.duplicado()) {
            return ResponseEntity.ok(resultado);
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/pagos/" + resultado.id()))
                .body(resultado);
    }
}
