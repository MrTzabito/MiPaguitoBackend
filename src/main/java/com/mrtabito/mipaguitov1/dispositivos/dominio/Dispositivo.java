package com.mrtabito.mipaguitov1.dispositivos.dominio;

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

import java.time.Instant;

// Celular del dueño que envía los pagos de Yape. Se autentica con un token que solo se muestra una vez
@Entity
@Table(name = "dispositivos")
@Getter
@Setter
@NoArgsConstructor
public class Dispositivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "negocio_id")
    private Negocio negocio;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(name = "token_hash", nullable = false, length = 64, unique = true)
    private String tokenHash;

    @Column(name = "celular_enmascarado", length = 20)
    private String celularEnmascarado;

    @Column(name = "titular_cuenta", length = 120)
    private String titularCuenta;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "ultimo_uso")
    private Instant ultimoUso;

    @Column(name = "creado_el", nullable = false)
    private Instant creadoEl = Instant.now();
}
