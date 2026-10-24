package com.mrtabito.mipaguitov1.validaciones.aplicacion;

import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Limita los intentos de validar códigos: un código de 3 dígitos tiene solo 1 000 combinaciones.
// Vive en memoria: con una sola instancia del backend alcanza; con varias, pasar a Redis.
@Component
@RequiredArgsConstructor
public class LimiteIntentos {

    private static final int MAXIMO_POR_MINUTO = 10;
    private static final int MAXIMO_NO_ENCONTRADOS_SEGUIDOS = 5;
    private static final Duration ESPERA = Duration.ofMinutes(2);

    private final Clock reloj;
    private final Map<Long, Registro> registros = new ConcurrentHashMap<>();

    public void verificar(Long trabajadorId) {
        registros.computeIfAbsent(trabajadorId, id -> new Registro()).intentar(Instant.now(reloj));
    }

    public void registrarNoEncontrado(Long trabajadorId) {
        registros.computeIfAbsent(trabajadorId, id -> new Registro()).fallar(Instant.now(reloj));
    }

    public void registrarExito(Long trabajadorId) {
        registros.computeIfAbsent(trabajadorId, id -> new Registro()).reiniciarFallos();
    }

    private static final class Registro {

        private Instant inicioVentana = Instant.EPOCH;
        private int intentosEnVentana;
        private int fallosSeguidos;
        private Instant bloqueadoHasta = Instant.EPOCH;

        synchronized void intentar(Instant ahora) {
            if (ahora.isBefore(bloqueadoHasta)) {
                throw demasiados();
            }
            if (ahora.isAfter(inicioVentana.plus(Duration.ofMinutes(1)))) {
                inicioVentana = ahora;
                intentosEnVentana = 0;
            }
            if (++intentosEnVentana > MAXIMO_POR_MINUTO) {
                throw demasiados();
            }
        }

        synchronized void fallar(Instant ahora) {
            if (++fallosSeguidos >= MAXIMO_NO_ENCONTRADOS_SEGUIDOS) {
                bloqueadoHasta = ahora.plus(ESPERA);
                fallosSeguidos = 0;
            }
        }

        synchronized void reiniciarFallos() {
            fallosSeguidos = 0;
        }

        private static ErrorNegocio demasiados() {
            return new ErrorNegocio(HttpStatus.TOO_MANY_REQUESTS, "demasiados_intentos",
                    "Demasiados intentos. Espera un momento antes de volver a intentar.");
        }
    }
}
