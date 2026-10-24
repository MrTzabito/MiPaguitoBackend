package com.mrtabito.mipaguitov1.auditoria.persistencia;

import com.mrtabito.mipaguitov1.auditoria.dominio.Auditoria;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {

    List<Auditoria> findAllByOrderByCreadoElDesc(Pageable limite);
}
