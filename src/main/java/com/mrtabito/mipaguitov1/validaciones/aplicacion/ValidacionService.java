package com.mrtabito.mipaguitov1.validaciones.aplicacion;

import com.mrtabito.mipaguitov1.autenticacion.dominio.Usuario;
import com.mrtabito.mipaguitov1.autenticacion.persistencia.UsuarioRepository;
import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.compartido.util.FechasLima;
import com.mrtabito.mipaguitov1.pagos.dominio.Pago;
import com.mrtabito.mipaguitov1.pagos.persistencia.PagoRepository;
import com.mrtabito.mipaguitov1.validaciones.web.ValidacionesDtos.CandidatoPago;
import com.mrtabito.mipaguitov1.validaciones.web.ValidacionesDtos.ResultadoValidacion;
import com.mrtabito.mipaguitov1.validaciones.web.ValidacionesDtos.Validacion;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

// Validación de pagos del trabajador. La regla "una sola vez" la garantiza el UPDATE condicional, no la lectura previa
@Service
@RequiredArgsConstructor
public class ValidacionService {

    private final PagoRepository pagos;
    private final UsuarioRepository usuarios;
    private final LimiteIntentos limite;
    private final Clock reloj;

    @Transactional
    public ResultadoValidacion validar(UsuarioActual trabajador, String codigo, Long pagoId) {
        limite.verificar(trabajador.id());
        LocalDate hoy = FechasLima.hoy(reloj);
        List<Pago> delCodigo = pagos.findByNegocioIdAndDiaLocalAndCodigoSeguridadOrderByFechaDesc(
                trabajador.negocioId(), hoy, codigo);
        if (delCodigo.isEmpty()) {
            limite.registrarNoEncontrado(trabajador.id());
            return new ResultadoValidacion("no_encontrado", null, null);
        }

        Pago objetivo;
        if (pagoId != null) {
            objetivo = delCodigo.stream().filter(pago -> pago.getId().equals(pagoId)).findFirst().orElse(null);
            if (objetivo == null) {
                limite.registrarNoEncontrado(trabajador.id());
                return new ResultadoValidacion("no_encontrado", null, null);
            }
        } else {
            List<Pago> pendientes = delCodigo.stream().filter(pago -> pago.getValidadoPor() == null).toList();
            if (pendientes.isEmpty()) {
                return new ResultadoValidacion("ya_validado", respuesta(delCodigo.get(0), trabajador), null);
            }
            if (pendientes.size() > 1) {
                List<CandidatoPago> candidatos = pendientes.stream()
                        .map(pago -> new CandidatoPago(pago.getId(), pago.getMonto(), pago.getNombrePagador(),
                                pago.getFecha()))
                        .toList();
                return new ResultadoValidacion("varios", null, candidatos);
            }
            objetivo = pendientes.get(0);
        }
        limite.registrarExito(trabajador.id());
        return intentarValidar(objetivo, trabajador);
    }

    @Transactional(readOnly = true)
    public List<Validacion> hoy(UsuarioActual trabajador) {
        return pagos.findByValidadoPorIdAndDiaLocalOrderByValidadoElDesc(trabajador.id(), FechasLima.hoy(reloj))
                .stream()
                .map(pago -> respuesta(pago, trabajador))
                .toList();
    }

    @Transactional(readOnly = true)
    public Validacion confirmar(UsuarioActual trabajador, Long pagoId) {
        return pagos.findByIdAndValidadoPorIdAndDiaLocal(pagoId, trabajador.id(), FechasLima.hoy(reloj))
                .map(pago -> respuesta(pago, trabajador))
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Pago no encontrado."));
    }

    private ResultadoValidacion intentarValidar(Pago objetivo, UsuarioActual trabajador) {
        Usuario quien = usuarios.findById(trabajador.id())
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Sesión inválida. Inicia sesión de nuevo."));
        int filas = pagos.validar(objetivo.getId(), trabajador.negocioId(), quien, Instant.now(reloj));
        Pago actualizado = pagos.findById(objetivo.getId())
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Pago no encontrado."));
        return new ResultadoValidacion(filas == 1 ? "validado" : "ya_validado",
                respuesta(actualizado, trabajador), null);
    }

    private static Validacion respuesta(Pago pago, UsuarioActual trabajador) {
        Usuario validador = pago.getValidadoPor();
        boolean propia = validador != null && validador.getId().equals(trabajador.id());
        return new Validacion(pago.getId(), pago.getMonto(), pago.getNombrePagador(), pago.getFecha(),
                validador == null ? null : validador.getNombre(), pago.getValidadoEl(), propia);
    }
}
