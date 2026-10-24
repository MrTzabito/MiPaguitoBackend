package com.mrtabito.mipaguitov1.autenticacion.dominio;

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

// Sesión abierta. Solo se guarda el hash del token; la misma familia es la misma sesión rotada
@Entity
@Table(name = "refresh_tokens")
@Getter
@Setter
@NoArgsConstructor
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "token_hash", nullable = false, length = 64, unique = true)
    private String tokenHash;

    @Column(nullable = false, length = 36)
    private String familia;

    @Column(name = "expira_el", nullable = false)
    private Instant expiraEl;

    @Column(name = "revocado_el")
    private Instant revocadoEl;

    @Column(name = "usado_el")
    private Instant usadoEl;

    @Column(length = 200)
    private String agente;

    @Column(name = "creado_el", nullable = false)
    private Instant creadoEl = Instant.now();
}
