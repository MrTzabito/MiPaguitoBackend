package com.mrtabito.mipaguitov1.configuracion.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

// Ajustes de la plataforma. Es una sola fila con id = 1
@Entity
@Table(name = "configuracion")
@Getter
@Setter
@NoArgsConstructor
public class Configuracion {

    public static final int ID_UNICO = 1;

    @Id
    @JdbcTypeCode(SqlTypes.TINYINT)
    private Integer id = ID_UNICO;

    @Column(name = "soporte_correo", nullable = false, length = 160)
    private String soporteCorreo;

    @Column(name = "soporte_whatsapp", nullable = false, length = 20)
    private String soporteWhatsapp;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "dias_aviso_vencimiento", nullable = false)
    private int diasAvisoVencimiento = 5;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "dias_gracia", nullable = false)
    private int diasGracia;

    @Column(name = "aviso_por_vencer", nullable = false)
    private boolean avisoPorVencer = true;

    @Column(name = "aviso_vencida", nullable = false)
    private boolean avisoVencida = true;

    @Column(name = "aviso_titular_nuevo", nullable = false)
    private boolean avisoTitularNuevo;

    @Column(name = "actualizado_el", nullable = false)
    private Instant actualizadoEl = Instant.now();
}
