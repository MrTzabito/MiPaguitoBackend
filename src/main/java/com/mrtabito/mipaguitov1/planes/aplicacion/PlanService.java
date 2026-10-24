package com.mrtabito.mipaguitov1.planes.aplicacion;

import com.mrtabito.mipaguitov1.auditoria.aplicacion.AuditoriaService;
import com.mrtabito.mipaguitov1.auditoria.dominio.TipoAuditoria;
import com.mrtabito.mipaguitov1.autenticacion.dominio.Usuario;
import com.mrtabito.mipaguitov1.autenticacion.persistencia.UsuarioRepository;
import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.planes.dominio.Plan;
import com.mrtabito.mipaguitov1.planes.persistencia.PlanRepository;
import com.mrtabito.mipaguitov1.planes.web.PlanesDtos.PlanRequest;
import com.mrtabito.mipaguitov1.planes.web.PlanesDtos.PlanResponse;
import com.mrtabito.mipaguitov1.suscripciones.persistencia.SuscripcionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlanService {

    private final PlanRepository planes;
    private final UsuarioRepository usuarios;
    private final SuscripcionRepository suscripciones;
    private final AuditoriaService auditoria;

    @Transactional(readOnly = true)
    public List<PlanResponse> listar() {
        return planes.findAllByOrderByPrecioAsc().stream().map(this::respuesta).toList();
    }

    @Transactional
    public PlanResponse crear(PlanRequest solicitud, UsuarioActual admin) {
        Plan plan = new Plan();
        aplicar(plan, solicitud);
        plan.setActivo(true);
        planes.save(plan);
        auditoria.registrar(usuarioDe(admin), "Creó plan", plan.getNombre(), TipoAuditoria.crear);
        return respuesta(plan);
    }

    @Transactional
    public PlanResponse actualizar(Long id, PlanRequest solicitud, UsuarioActual admin) {
        Plan plan = buscar(id);
        aplicar(plan, solicitud);
        auditoria.registrar(usuarioDe(admin), "Editó plan", plan.getNombre(), TipoAuditoria.editar);
        return respuesta(plan);
    }

    @Transactional
    public PlanResponse cambiarEstado(Long id, boolean activo, UsuarioActual admin) {
        Plan plan = buscar(id);
        plan.setActivo(activo);
        auditoria.registrar(usuarioDe(admin), activo ? "Activó plan" : "Desactivó plan", plan.getNombre(),
                activo ? TipoAuditoria.activar : TipoAuditoria.desactivar);
        return respuesta(plan);
    }

    private void aplicar(Plan plan, PlanRequest solicitud) {
        plan.setNombre(solicitud.nombre());
        plan.setPrecio(solicitud.precio());
        plan.setMaxTrabajadores(solicitud.maxTrabajadores());
        plan.setDescripcion(solicitud.descripcion() == null ? "" : solicitud.descripcion());
    }

    private Plan buscar(Long id) {
        return planes.findById(id).orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Plan no encontrado."));
    }

    private Usuario usuarioDe(UsuarioActual actual) {
        return usuarios.findById(actual.id())
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Sesión inválida. Inicia sesión de nuevo."));
    }

    private PlanResponse respuesta(Plan plan) {
        long titularesActivos = suscripciones.countVigentesDePlan(plan.getId(), java.time.LocalDate.now());
        return new PlanResponse(plan.getId(), plan.getNombre(), plan.getPrecio(), plan.getMaxTrabajadores(),
                plan.getDuracionDias(), plan.isActivo(), plan.getDescripcion(), titularesActivos);
    }
}
