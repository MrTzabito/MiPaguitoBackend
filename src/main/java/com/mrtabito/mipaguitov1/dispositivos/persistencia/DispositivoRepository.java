package com.mrtabito.mipaguitov1.dispositivos.persistencia;

import com.mrtabito.mipaguitov1.dispositivos.dominio.Dispositivo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DispositivoRepository extends JpaRepository<Dispositivo, Long> {

    Optional<Dispositivo> findByTokenHash(String tokenHash);

    List<Dispositivo> findByNegocioIdOrderByCreadoElDesc(Long negocioId);

    Optional<Dispositivo> findFirstByNegocioIdAndActivoTrueOrderByCreadoElDesc(Long negocioId);

    Optional<Dispositivo> findByIdAndNegocioId(Long id, Long negocioId);
}
