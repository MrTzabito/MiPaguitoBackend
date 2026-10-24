package com.mrtabito.mipaguitov1.autenticacion.persistencia;

import com.mrtabito.mipaguitov1.autenticacion.dominio.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update RefreshToken r set r.revocadoEl = :ahora where r.familia = :familia and r.revocadoEl is null")
    int revocarFamilia(@Param("familia") String familia, @Param("ahora") Instant ahora);

    @Modifying
    @Query("update RefreshToken r set r.revocadoEl = :ahora where r.usuario.id = :usuarioId and r.revocadoEl is null")
    int revocarDeUsuario(@Param("usuarioId") Long usuarioId, @Param("ahora") Instant ahora);

    @Modifying
    @Query("delete from RefreshToken r where r.expiraEl < :limite")
    int eliminarExpiradosAntesDe(@Param("limite") Instant limite);
}
