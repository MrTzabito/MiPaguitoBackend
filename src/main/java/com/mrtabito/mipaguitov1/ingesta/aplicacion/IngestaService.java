package com.mrtabito.mipaguitov1.ingesta.aplicacion;

import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.compartido.util.Criptografia;
import com.mrtabito.mipaguitov1.dispositivos.dominio.Dispositivo;
import com.mrtabito.mipaguitov1.dispositivos.persistencia.DispositivoRepository;
import com.mrtabito.mipaguitov1.ingesta.web.IngestaDtos.IngestaPagoRequest;
import com.mrtabito.mipaguitov1.ingesta.web.IngestaDtos.IngestaResponse;
import com.mrtabito.mipaguitov1.negocios.aplicacion.AccesoNegocioService;
import com.mrtabito.mipaguitov1.negocios.aplicacion.EstadoAcceso;
import com.mrtabito.mipaguitov1.notificaciones.dominio.Notificacion;
import com.mrtabito.mipaguitov1.notificaciones.dominio.TipoNotificacion;
import com.mrtabito.mipaguitov1.notificaciones.persistencia.NotificacionRepository;
import com.mrtabito.mipaguitov1.pagos.dominio.Pago;
import com.mrtabito.mipaguitov1.pagos.persistencia.PagoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

// Recibe los Yape que capta el celular del dueño. Se autentica como dispositivo, no como usuario.
// Reenviar el mismo pago no crea otro: id_externo es la clave para no duplicar
@Service
@RequiredArgsConstructor
public class IngestaService {

    private static final Duration TOLERANCIA_FUTURO = Duration.ofMinutes(5);

    private final DispositivoRepository dispositivos;
    private final PagoRepository pagos;
    private final NotificacionRepository notificaciones;
    private final AccesoNegocioService acceso;
    private final TransactionTemplate transacciones;
    private final Clock reloj;

    public IngestaResponse registrar(String tokenDispositivo, IngestaPagoRequest solicitud) {
        if (tokenDispositivo == null || tokenDispositivo.isBlank()) {
            throw new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Falta el token del dispositivo.");
        }
        String hash = Criptografia.sha256(tokenDispositivo);
        try {
            return transacciones.execute(estado -> guardar(hash, solicitud));
        } catch (DataIntegrityViolationException carrera) {
            // Dos envíos del mismo pago llegaron a la vez: el que ganó ya quedó guardado
            Long negocioId = dispositivos.findByTokenHash(hash)
                    .map(d -> d.getNegocio().getId())
                    .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Dispositivo no autorizado."));
            return pagos.findByNegocioIdAndIdExterno(negocioId, solicitud.idExterno())
                    .map(existente -> new IngestaResponse(existente.getId(), true))
                    .orElseThrow(() -> carrera);
        }
    }

    private IngestaResponse guardar(String hashToken, IngestaPagoRequest solicitud) {
        Dispositivo dispositivo = dispositivos.findByTokenHash(hashToken)
                .filter(Dispositivo::isActivo)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Dispositivo no autorizado."));
        var negocio = dispositivo.getNegocio();

        EstadoAcceso estado = acceso.estadoDeNegocio(negocio);
        if (estado != EstadoAcceso.ACTIVO) {
            throw new ErrorNegocio(HttpStatus.FORBIDDEN, estado.valor(), estado.mensaje());
        }

        var existente = pagos.findByNegocioIdAndIdExterno(negocio.getId(), solicitud.idExterno());
        if (existente.isPresent()) {
            return new IngestaResponse(existente.get().getId(), true);
        }

        Instant ahora = Instant.now(reloj);
        if (solicitud.fecha().isAfter(ahora.plus(TOLERANCIA_FUTURO))) {
            throw new ErrorNegocio(HttpStatus.UNPROCESSABLE_ENTITY, "La fecha del pago está en el futuro.");
        }

        Pago pago = new Pago();
        pago.setNegocio(negocio);
        pago.setDispositivo(dispositivo);
        pago.setIdExterno(solicitud.idExterno());
        pago.setNombrePagador(solicitud.nombrePagador() == null || solicitud.nombrePagador().isBlank()
                ? null : solicitud.nombrePagador().trim());
        pago.setCodigoSeguridad(solicitud.codigoSeguridad());
        pago.setMonto(solicitud.monto());
        pago.setFecha(solicitud.fecha());
        pago.setDiaLocal(solicitud.fecha().atZone(reloj.getZone()).toLocalDate());
        pagos.save(pago);

        Notificacion aviso = new Notificacion();
        aviso.setNegocio(negocio);
        aviso.setTipo(TipoNotificacion.pago_nuevo);
        aviso.setTitulo("Pago nuevo: S/ " + solicitud.monto().setScale(2, RoundingMode.HALF_UP).toPlainString());
        aviso.setTexto("De " + (pago.getNombrePagador() == null ? "Sin nombre" : pago.getNombrePagador())
                + " · Código " + pago.getCodigoSeguridad());
        aviso.setPago(pago);
        notificaciones.save(aviso);

        dispositivo.setUltimoUso(ahora);
        return new IngestaResponse(pago.getId(), false);
    }
}
