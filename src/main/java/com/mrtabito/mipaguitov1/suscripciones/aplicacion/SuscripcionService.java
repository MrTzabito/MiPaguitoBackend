package com.mrtabito.mipaguitov1.suscripciones.aplicacion;

import com.mrtabito.mipaguitov1.auditoria.aplicacion.AuditoriaService;
import com.mrtabito.mipaguitov1.auditoria.dominio.TipoAuditoria;
import com.mrtabito.mipaguitov1.autenticacion.dominio.Usuario;
import com.mrtabito.mipaguitov1.autenticacion.persistencia.UsuarioRepository;
import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.compartido.util.FechasLima;
import com.mrtabito.mipaguitov1.negocios.dominio.Negocio;
import com.mrtabito.mipaguitov1.negocios.persistencia.NegocioRepository;
import com.mrtabito.mipaguitov1.planes.dominio.Plan;
import com.mrtabito.mipaguitov1.planes.persistencia.PlanRepository;
import com.mrtabito.mipaguitov1.suscripciones.dominio.Suscripcion;
import com.mrtabito.mipaguitov1.suscripciones.persistencia.SuscripcionRepository;
import com.mrtabito.mipaguitov1.suscripciones.web.SuscripcionesDtos.PlanSuscripcion;
import com.mrtabito.mipaguitov1.suscripciones.web.SuscripcionesDtos.PorNegocioResponse;
import com.mrtabito.mipaguitov1.suscripciones.web.SuscripcionesDtos.SuscripcionResponse;
import com.mrtabito.mipaguitov1.suscripciones.web.SuscripcionesDtos.TitularNegocio;
import com.mrtabito.mipaguitov1.suscripciones.web.SuscripcionesDtos.UltimaSuscripcion;
import com.mrtabito.mipaguitov1.suscripciones.web.SuscripcionesDtos.NegocioResumen;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SuscripcionService {

    private final SuscripcionRepository suscripciones;
    private final NegocioRepository negocios;
    private final PlanRepository planes;
    private final UsuarioRepository usuarios;
    private final AuditoriaService auditoria;
    private final Clock reloj;

    @Transactional
    public SuscripcionResponse contratar(Long negocioId, Long planId, UsuarioActual admin) {
        Negocio negocio = negocios.findById(negocioId)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Negocio no encontrado."));
        if (!negocio.isActivo()) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "El negocio está desactivado. Actívalo antes de renovar.");
        }
        Plan plan = planes.findById(planId).filter(Plan::isActivo)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNPROCESSABLE_ENTITY, "El plan no existe o está inactivo."));
        Optional<Suscripcion> anterior = suscripciones.findFirstByNegocioIdOrderByFinDesc(negocioId);
        Usuario registrador = usuarioDe(admin);
        Suscripcion nueva = suscripciones.save(
                Suscripcion.contratar(negocio, plan, anterior, FechasLima.hoy(reloj), registrador));
        auditoria.registrar(registrador, anterior.isPresent() ? "Renovó suscripción" : "Contrató suscripción",
                negocio.getNombre() + " · " + plan.getNombre(), TipoAuditoria.renovar);
        return respuesta(nueva);
    }

    @Transactional(readOnly = true)
    public List<SuscripcionResponse> porNegocio(Long negocioId) {
        return suscripciones.findByNegocioIdOrderByInicioDesc(negocioId).stream().map(this::respuesta).toList();
    }

    @Transactional(readOnly = true)
    public List<SuscripcionResponse> mias(UsuarioActual actual) {
        return suscripciones.findByNegocioIdOrderByInicioDesc(actual.negocioId()).stream().map(this::respuesta).toList();
    }

    @Transactional(readOnly = true)
    public List<PorNegocioResponse> resumenPorNegocio() {
        return negocios.findAll().stream().map(negocio -> {
            Optional<Suscripcion> ultima = suscripciones.findFirstByNegocioIdOrderByFinDesc(negocio.getId());
            var negocioResumen = new NegocioResumen(negocio.getId(), negocio.getNombre(),
                    new TitularNegocio(negocio.getTitularNombre()), negocio.isActivo());
            PlanSuscripcion plan = ultima.map(s -> planDe(s.getPlan())).orElse(null);
            UltimaSuscripcion periodo = ultima.map(s -> new UltimaSuscripcion(
                    FechasLima.inicioDelDia(s.getInicio(), reloj), FechasLima.inicioDelDia(s.getFin(), reloj)))
                    .orElse(null);
            return new PorNegocioResponse(negocioResumen, plan, periodo);
        }).toList();
    }

    private SuscripcionResponse respuesta(Suscripcion suscripcion) {
        return new SuscripcionResponse(suscripcion.getId(), suscripcion.getNegocio().getId(),
                planDe(suscripcion.getPlan()),
                FechasLima.inicioDelDia(suscripcion.getInicio(), reloj),
                FechasLima.inicioDelDia(suscripcion.getFin(), reloj),
                suscripcion.getMonto(), suscripcion.getRegistradoPor().getNombre());
    }

    private static PlanSuscripcion planDe(Plan plan) {
        return new PlanSuscripcion(plan.getId(), plan.getNombre(), plan.getPrecio(), plan.getMaxTrabajadores());
    }

    private Usuario usuarioDe(UsuarioActual actual) {
        return usuarios.findById(actual.id())
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Sesión inválida. Inicia sesión de nuevo."));
    }
}
