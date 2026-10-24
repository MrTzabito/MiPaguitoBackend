package com.mrtabito.mipaguitov1.pagos.dominio;

import com.mrtabito.mipaguitov1.autenticacion.dominio.Usuario;
import com.mrtabito.mipaguitov1.dispositivos.dominio.Dispositivo;
import com.mrtabito.mipaguitov1.negocios.dominio.Negocio;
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

// Cada Yape recibido. El celular solo manda cliente, código, monto y fecha; la validación la agrega el sistema
@Entity
@Table(name = "pagos")
@Getter
@Setter
@NoArgsConstructor
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "negocio_id")
    private Negocio negocio;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dispositivo_id")
    private Dispositivo dispositivo;

    @Column(name = "id_externo", nullable = false, length = 100)
    private String idExterno;

    @Column(name = "nombre_pagador", length = 120)
    private String nombrePagador;

    @Column(name = "codigo_seguridad", nullable = false, length = 3)
    private String codigoSeguridad;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(nullable = false)
    private Instant fecha;

    @Column(name = "dia_local", nullable = false)
    private LocalDate diaLocal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "validado_por")
    private Usuario validadoPor;

    @Column(name = "validado_el")
    private Instant validadoEl;

    @Column(name = "creado_el", nullable = false)
    private Instant creadoEl = Instant.now();
}
