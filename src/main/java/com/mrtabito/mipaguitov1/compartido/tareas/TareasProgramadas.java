package com.mrtabito.mipaguitov1.compartido.tareas;

import com.mrtabito.mipaguitov1.autenticacion.persistencia.RefreshTokenRepository;
import com.mrtabito.mipaguitov1.compartido.util.FechasLima;
import com.mrtabito.mipaguitov1.configuracion.dominio.Configuracion;
import com.mrtabito.mipaguitov1.configuracion.persistencia.ConfiguracionRepository;
import com.mrtabito.mipaguitov1.negocios.dominio.Negocio;
import com.mrtabito.mipaguitov1.negocios.persistencia.NegocioRepository;
import com.mrtabito.mipaguitov1.notificaciones.dominio.Notificacion;
import com.mrtabito.mipaguitov1.notificaciones.dominio.TipoNotificacion;
import com.mrtabito.mipaguitov1.notificaciones.persistencia.NotificacionRepository;
import com.mrtabito.mipaguitov1.suscripciones.dominio.Suscripcion;
import com.mrtabito.mipaguitov1.suscripciones.persistencia.SuscripcionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

// Tareas diarias en hora de Lima: avisos de vencimiento y limpieza de datos que ya no sirven
@Slf4j
@Component
@RequiredArgsConstructor
public class TareasProgramadas {

    private static final String ZONA = "America/Lima";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("es-PE"));

    private final NegocioRepository negocios;
    private final SuscripcionRepository suscripciones;
    private final NotificacionRepository notificaciones;
    private final ConfiguracionRepository configuraciones;
    private final RefreshTokenRepository refreshTokens;
    private final Clock reloj;

    @Scheduled(cron = "0 0 8 * * *", zone = ZONA)
    @Transactional
    public void avisarVencimientos() {
        Configuracion configuracion = configuraciones.findById(Configuracion.ID_UNICO).orElseThrow();
        LocalDate hoy = FechasLima.hoy(reloj);
        Instant inicioDeHoy = FechasLima.inicioDelDia(hoy, reloj);
        for (Negocio negocio : negocios.findAll()) {
            suscripciones.findFirstByNegocioIdOrderByFinDesc(negocio.getId()).ifPresent(ultima -> {
                LocalDate fin = ultima.getFin();
                if (configuracion.isAvisoPorVencer() && fin.equals(hoy.plusDays(configuracion.getDiasAvisoVencimiento()))) {
                    avisar(negocio, "Tu suscripción vence pronto",
                            "Vence el " + fin.format(FECHA) + ". Renuévala para no perder el acceso.", inicioDeHoy);
                }
                if (configuracion.isAvisoVencida() && fin.equals(hoy.minusDays(1))) {
                    avisar(negocio, "Tu suscripción venció",
                            "Venció el " + fin.format(FECHA) + ". Renuévala para seguir operando.", inicioDeHoy);
                }
            });
        }
    }

    @Scheduled(cron = "0 0 3 * * *", zone = ZONA)
    @Transactional
    public void limpiarDatosVencidos() {
        Instant ahora = Instant.now(reloj);
        int sesiones = refreshTokens.eliminarExpiradosAntesDe(ahora.minus(Duration.ofDays(7)));
        log.info("Limpieza diaria: {} sesiones eliminadas", sesiones);
    }

    // Evita repetir el mismo aviso si la tarea se ejecuta dos veces el mismo día
    private void avisar(Negocio negocio, String titulo, String texto, Instant desde) {
        if (notificaciones.existsByNegocioIdAndTipoAndTituloAndCreadoElGreaterThanEqual(
                negocio.getId(), TipoNotificacion.suscripcion, titulo, desde)) {
            return;
        }
        Notificacion aviso = new Notificacion();
        aviso.setNegocio(negocio);
        aviso.setTipo(TipoNotificacion.suscripcion);
        aviso.setTitulo(titulo);
        aviso.setTexto(texto);
        notificaciones.save(aviso);
    }
}
