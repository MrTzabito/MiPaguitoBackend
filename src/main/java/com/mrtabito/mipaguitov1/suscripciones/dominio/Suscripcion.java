package com.mrtabito.mipaguitov1.suscripciones.dominio;

import com.mrtabito.mipaguitov1.autenticacion.dominio.Usuario;
import com.mrtabito.mipaguitov1.negocios.dominio.Negocio;
import com.mrtabito.mipaguitov1.planes.dominio.Plan;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

// Periodo pagado de un negocio con un plan. Cada renovación o cambio crea una fila nueva
@Entity
@Table(name = "suscripciones")
@Getter
@Setter
@NoArgsConstructor
public class Suscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "negocio_id")
    private Negocio negocio;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id")
    private Plan plan;

    @Column(nullable = false)
    private LocalDate inicio;

    @Column(nullable = false)
    private LocalDate fin;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal monto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registrado_por")
    private Usuario registradoPor;

    @Column(name = "creado_el", nullable = false)
    private Instant creadoEl = Instant.now();

    // Nueva renovación: si la vigente aún no vence, empieza el día en que termina; si ya venció, empieza hoy
    public static Suscripcion contratar(Negocio negocio, Plan plan, Optional<Suscripcion> anterior,
                                        LocalDate hoy, Usuario registradoPor) {
        LocalDate inicio = anterior
                .map(Suscripcion::getFin)
                .filter(fin -> fin.isAfter(hoy))
                .orElse(hoy);
        Suscripcion suscripcion = new Suscripcion();
        suscripcion.setNegocio(negocio);
        suscripcion.setPlan(plan);
        suscripcion.setInicio(inicio);
        suscripcion.setFin(inicio.plusDays(plan.getDuracionDias()));
        suscripcion.setMonto(plan.getPrecio());
        suscripcion.setRegistradoPor(registradoPor);
        return suscripcion;
    }
}
