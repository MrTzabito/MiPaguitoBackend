package com.mrtabito.mipaguitov1.negocios.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

// Negocio del titular. Todo lo operativo (trabajadores, pagos, dispositivos) cuelga de aquí
@Entity
@Table(name = "negocios")
@Getter
@Setter
@NoArgsConstructor
public class Negocio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 60)
    private String rubro;

    @Column(nullable = false, length = 80)
    private String distrito;

    @Column(nullable = false, length = 200)
    private String direccion;

    @Column(nullable = false, length = 11, unique = true)
    private String ruc;

    @Column(name = "titular_nombre", nullable = false, length = 120)
    private String titularNombre;

    @Column(name = "titular_telefono", nullable = false, length = 20)
    private String titularTelefono;

    @Column(name = "titular_email", nullable = false, length = 160)
    private String titularEmail;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "creado_el", nullable = false)
    private Instant creadoEl = Instant.now();
}
