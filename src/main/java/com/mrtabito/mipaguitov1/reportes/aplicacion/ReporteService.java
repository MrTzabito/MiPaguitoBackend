package com.mrtabito.mipaguitov1.reportes.aplicacion;

import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.compartido.util.FechasLima;
import com.mrtabito.mipaguitov1.configuracion.dominio.Configuracion;
import com.mrtabito.mipaguitov1.configuracion.persistencia.ConfiguracionRepository;
import com.mrtabito.mipaguitov1.negocios.dominio.Negocio;
import com.mrtabito.mipaguitov1.negocios.persistencia.NegocioRepository;
import com.mrtabito.mipaguitov1.planes.persistencia.PlanRepository;
import com.mrtabito.mipaguitov1.reportes.web.ReportesDtos.Indicadores;
import com.mrtabito.mipaguitov1.reportes.web.ReportesDtos.PlanReporte;
import com.mrtabito.mipaguitov1.reportes.web.ReportesDtos.Punto;
import com.mrtabito.mipaguitov1.reportes.web.ReportesDtos.ReporteResponse;
import com.mrtabito.mipaguitov1.suscripciones.dominio.Suscripcion;
import com.mrtabito.mipaguitov1.suscripciones.persistencia.SuscripcionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

// Panel del admin. Se calcula en memoria: con los volúmenes de un SaaS pequeño esto es suficiente
@Service
@RequiredArgsConstructor
public class ReporteService {

    private static final Locale ESPANOL = Locale.forLanguageTag("es-PE");

    private final NegocioRepository negocios;
    private final SuscripcionRepository suscripciones;
    private final PlanRepository planes;
    private final ConfiguracionRepository configuraciones;
    private final Clock reloj;

    @Transactional(readOnly = true)
    public ReporteResponse plataforma(int meses) {
        if (meses != 3 && meses != 6) {
            throw new ErrorNegocio(HttpStatus.UNPROCESSABLE_ENTITY, "meses debe ser 3 o 6.");
        }
        LocalDate hoy = FechasLima.hoy(reloj);
        int diasAviso = configuraciones.findById(Configuracion.ID_UNICO)
                .map(Configuracion::getDiasAvisoVencimiento).orElse(5);

        List<Negocio> todos = negocios.findAll();
        List<Suscripcion> todasLasSuscripciones = suscripciones.findAll();
        Map<Long, List<Suscripcion>> porNegocio = todasLasSuscripciones.stream()
                .collect(Collectors.groupingBy(s -> s.getNegocio().getId()));
        Map<Long, Suscripcion> ultimaPorNegocio = new LinkedHashMap<>();
        porNegocio.forEach((negocioId, lista) -> lista.stream()
                .max(Comparator.comparing(Suscripcion::getFin))
                .ifPresent(ultima -> ultimaPorNegocio.put(negocioId, ultima)));

        List<Negocio> activos = todos.stream().filter(Negocio::isActivo).toList();
        List<Suscripcion> vigentes = activos.stream()
                .map(n -> ultimaPorNegocio.get(n.getId()))
                .filter(Objects::nonNull)
                .filter(s -> !s.getFin().isBefore(hoy))
                .toList();

        LocalDate inicioMes = hoy.withDayOfMonth(1);
        LocalDate hace90Dias = hoy.minusDays(90);
        long nuevosMes = todos.stream().filter(n -> enFecha(n.getCreadoEl()).isAfter(inicioMes.minusDays(1))).count();
        long nuevos90 = todos.stream().filter(n -> !enFecha(n.getCreadoEl()).isBefore(hace90Dias)).count();
        long porVencer = ultimaPorNegocio.values().stream()
                .filter(s -> !s.getFin().isBefore(hoy) && !s.getFin().isAfter(hoy.plusDays(diasAviso)))
                .count();
        long vencidas = ultimaPorNegocio.values().stream().filter(s -> s.getFin().isBefore(hoy)).count();
        BigDecimal ingresoPromedio = vigentes.isEmpty() ? BigDecimal.ZERO
                : vigentes.stream().map(Suscripcion::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(vigentes.size()), 2, RoundingMode.HALF_UP);
        long conAlgunaSuscripcion = porNegocio.size();
        long conRenovacion = porNegocio.values().stream().filter(lista -> lista.size() >= 2).count();
        double tasaRenovacion = conAlgunaSuscripcion == 0 ? 0
                : Math.round(conRenovacion * 1000.0 / conAlgunaSuscripcion) / 10.0;

        var indicadores = new Indicadores(activos.size(), nuevosMes, nuevos90, vigentes.size(), porVencer, vencidas,
                ingresoPromedio, tasaRenovacion);

        List<Punto> ingresosPorMes = new ArrayList<>();
        YearMonth mesActual = YearMonth.from(hoy);
        for (int i = meses - 1; i >= 0; i--) {
            YearMonth mes = mesActual.minusMonths(i);
            BigDecimal total = todasLasSuscripciones.stream()
                    .filter(s -> YearMonth.from(enFecha(s.getCreadoEl())).equals(mes))
                    .map(Suscripcion::getMonto)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            ingresosPorMes.add(new Punto(etiqueta(mes), total));
        }

        List<Punto> titularesPorPlan = ultimaPorNegocio.values().stream()
                .collect(Collectors.groupingBy(s -> s.getPlan().getNombre(), LinkedHashMap::new, Collectors.counting()))
                .entrySet().stream()
                .map(e -> new Punto(e.getKey(), e.getValue()))
                .toList();

        List<Punto> titularesPorRubro = todos.stream()
                .collect(Collectors.groupingBy(Negocio::getRubro, LinkedHashMap::new, Collectors.counting()))
                .entrySet().stream()
                .map(e -> new Punto(e.getKey(), e.getValue()))
                .toList();

        List<PlanReporte> planesReporte = planes.findAllByOrderByPrecioAsc().stream()
                .map(plan -> new PlanReporte(plan.getId(), plan.getNombre(), plan.getPrecio(),
                        plan.getMaxTrabajadores(),
                        vigentes.stream().filter(s -> s.getPlan().getId().equals(plan.getId())).count()))
                .toList();

        return new ReporteResponse(indicadores, ingresosPorMes, titularesPorPlan, titularesPorRubro, planesReporte);
    }

    private LocalDate enFecha(java.time.Instant instante) {
        return instante.atZone(reloj.getZone()).toLocalDate();
    }

    private static String etiqueta(YearMonth mes) {
        return mes.getMonth().getDisplayName(TextStyle.SHORT, ESPANOL);
    }
}
