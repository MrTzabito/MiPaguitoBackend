package com.mrtabito.mipaguitov1.configuracion.aplicacion;

import com.mrtabito.mipaguitov1.autenticacion.dominio.Rol;
import com.mrtabito.mipaguitov1.autenticacion.persistencia.UsuarioRepository;
import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.configuracion.dominio.Configuracion;
import com.mrtabito.mipaguitov1.configuracion.persistencia.ConfiguracionRepository;
import com.mrtabito.mipaguitov1.configuracion.web.ConfiguracionController.ConfiguracionResponse;
import com.mrtabito.mipaguitov1.configuracion.web.ConfiguracionController.ActualizarConfiguracionRequest;
import com.mrtabito.mipaguitov1.configuracion.web.ConfiguracionController.AdminResumen;
import com.mrtabito.mipaguitov1.configuracion.web.ConfiguracionController.Avisos;
import com.mrtabito.mipaguitov1.configuracion.web.ConfiguracionController.Soporte;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ConfiguracionService {

    private static final Set<Integer> DIAS_AVISO_PERMITIDOS = Set.of(3, 5, 7);

    private final ConfiguracionRepository configuraciones;
    private final UsuarioRepository usuarios;

    @Transactional(readOnly = true)
    public ConfiguracionResponse obtener() {
        return respuesta(actual());
    }

    @Transactional
    public ConfiguracionResponse actualizar(ActualizarConfiguracionRequest cambios) {
        Configuracion configuracion = actual();
        if (cambios.soporte() != null) {
            if (cambios.soporte().correo() != null) {
                configuracion.setSoporteCorreo(cambios.soporte().correo());
            }
            if (cambios.soporte().whatsapp() != null) {
                configuracion.setSoporteWhatsapp(cambios.soporte().whatsapp());
            }
        }
        if (cambios.diasAvisoVencimiento() != null) {
            if (!DIAS_AVISO_PERMITIDOS.contains(cambios.diasAvisoVencimiento())) {
                throw new ErrorNegocio(HttpStatus.UNPROCESSABLE_ENTITY, "Los días de aviso deben ser 3, 5 o 7.");
            }
            configuracion.setDiasAvisoVencimiento(cambios.diasAvisoVencimiento());
        }
        if (cambios.avisos() != null) {
            if (cambios.avisos().porVencer() != null) {
                configuracion.setAvisoPorVencer(cambios.avisos().porVencer());
            }
            if (cambios.avisos().vencida() != null) {
                configuracion.setAvisoVencida(cambios.avisos().vencida());
            }
            if (cambios.avisos().titularNuevo() != null) {
                configuracion.setAvisoTitularNuevo(cambios.avisos().titularNuevo());
            }
        }
        return respuesta(configuracion);
    }

    private Configuracion actual() {
        return configuraciones.findById(Configuracion.ID_UNICO)
                .orElseThrow(() -> new IllegalStateException("Falta la fila de configuración"));
    }

    private ConfiguracionResponse respuesta(Configuracion configuracion) {
        List<AdminResumen> administradores = usuarios.findByRolOrderByNombreAsc(Rol.admin).stream()
                .map(admin -> new AdminResumen(admin.getNombre(), admin.getIdentificador(), admin.getCargo()))
                .toList();
        return new ConfiguracionResponse(
                new Soporte(configuracion.getSoporteCorreo(), configuracion.getSoporteWhatsapp()),
                configuracion.getDiasAvisoVencimiento(),
                configuracion.getDiasGracia(),
                new Avisos(configuracion.isAvisoPorVencer(), configuracion.isAvisoVencida(),
                        configuracion.isAvisoTitularNuevo()),
                administradores);
    }
}
