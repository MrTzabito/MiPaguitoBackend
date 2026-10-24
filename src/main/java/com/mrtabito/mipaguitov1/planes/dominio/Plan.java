package com.mrtabito.mipaguitov1.planes.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

// Plan que vende el admin. Define el precio, la duración y el máximo de trabajadores activos
@Entity
@Table(name = "planes")
@Getter
@Setter
@NoArgsConstructor
public class Plan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60, unique = true)
    private String nombre;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal precio;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "max_trabajadores", nullable = false)
    private int maxTrabajadores;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "duracion_dias", nullable = false)
    private int duracionDias = 30;

    @Column(nullable = false, length = 255)
    private String descripcion = "";

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "creado_el", nullable = false)
    private Instant creadoEl = Instant.now();
}
