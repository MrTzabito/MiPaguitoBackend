package com.mrtabito.mipaguitov1.autenticacion.aplicacion;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class CorreoService {

    public void enviarCodigoRecuperacion(String destino, String codigo) {
        log.warn("Correo no configurado: no se envió el código de recuperación a {}", destino);
    }

    public void enviarContrasenaTemporal(String destino, String nombre) {
        log.warn("Correo no configurado: no se envió la contraseña temporal a {}", destino);
    }
}
