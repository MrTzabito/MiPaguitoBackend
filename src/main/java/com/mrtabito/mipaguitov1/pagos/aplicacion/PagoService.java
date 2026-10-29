package com.mrtabito.mipaguitov1.pagos.aplicacion;

import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.compartido.util.FechasLima;
import com.mrtabito.mipaguitov1.pagos.dominio.Pago;
import com.mrtabito.mipaguitov1.pagos.persistencia.PagoRepository;
import com.mrtabito.mipaguitov1.pagos.web.PagosDtos.PagoResponse;
import com.mrtabito.mipaguitov1.pagos.web.PagosDtos.ValidacionPago;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

// Consulta de pagos del titular. Siempre filtra por el negocio del token, nunca por datos de la URL
@Service
@RequiredArgsConstructor
public class PagoService {

    private static final int LIMITE_POR_DEFECTO = 500;
    private static final int LIMITE_MAXIMO = 500;
    private static final List<String> ESTADOS = List.of("todos", "pendiente", "validado");

    private final PagoRepository pagos;
    private final Clock reloj;

    @Transactional(readOnly = true)
    public List<PagoResponse> listar(UsuarioActual titular, String desde, String hasta, String estado, String q,
                                     Integer limite) {
        String estadoFiltro = estado == null || estado.isBlank() ? "todos" : estado;
        if (!ESTADOS.contains(estadoFiltro)) {
            throw new ErrorNegocio(HttpStatus.UNPROCESSABLE_ENTITY, "El estado debe ser pendiente o validado.");
        }
        String codigo = "";
        BigDecimal monto = BigDecimal.valueOf(-1);
        String nombre = "%";
        if (q != null && !q.isBlank()) {
            String texto = q.trim();
            if (texto.matches("\\d{3}")) {
                codigo = texto;
            } else if (texto.matches("\\d+(\\.\\d{1,2})?")) {
                monto = new BigDecimal(texto);
            } else {
                nombre = "%" + texto.toLowerCase(Locale.ROOT) + "%";
            }
        }
        int tope = limite == null ? LIMITE_POR_DEFECTO : Math.min(Math.max(limite, 1), LIMITE_MAXIMO);

        return pagos.buscar(titular.negocioId(),
                        inicio(desde, Instant.EPOCH),
                        fin(hasta),
                        estadoFiltro, codigo, monto, nombre, PageRequest.of(0, tope))
                .stream()
                .map(PagoService::respuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public PagoResponse obtener(UsuarioActual titular, Long id) {
        return pagos.findByIdAndNegocioId(id, titular.negocioId())
                .map(PagoService::respuesta)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Pago no encontrado."));
    }

    // Acepta un instante ISO o una fecha (yyyy-MM-dd). Una fecha se toma a medianoche de Lima
    private Instant inicio(String valor, Instant porDefecto) {
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            valor = valor.trim();
            if (valor.contains("T")) {
                return Instant.parse(valor);
            }
            return FechasLima.inicioDelDia(LocalDate.parse(valor), reloj);
        } catch (Exception error) {
            throw new ErrorNegocio(HttpStatus.UNPROCESSABLE_ENTITY, "La fecha \"" + valor + "\" no es válida.");
        }
    }

    // Una fecha sola incluye todo ese día: "hasta 2026-10-23" llega hasta el final del 23 en Lima
    private Instant fin(String valor) {
        if (valor == null || valor.isBlank()) {
            return Instant.parse("9999-12-31T00:00:00Z");
        }
        try {
            valor = valor.trim();
            if (valor.contains("T")) {
                return Instant.parse(valor);
            }
            return FechasLima.inicioDelDia(LocalDate.parse(valor).plusDays(1), reloj);
        } catch (Exception error) {
            throw new ErrorNegocio(HttpStatus.UNPROCESSABLE_ENTITY, "La fecha \"" + valor + "\" no es válida.");
        }
    }

    static PagoResponse respuesta(Pago pago) {
        ValidacionPago validacion = pago.getValidadoPor() == null ? null
                : new ValidacionPago(pago.getValidadoPor().getNombre(), pago.getValidadoEl());
        return new PagoResponse(pago.getId(), pago.getNombrePagador(), pago.getCodigoSeguridad(), pago.getMonto(),
                pago.getFecha(), validacion);
    }
}
