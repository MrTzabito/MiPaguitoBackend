package com.mrtabito.mipaguitov1.negocios.persistencia;

import com.mrtabito.mipaguitov1.negocios.dominio.Negocio;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NegocioRepository extends JpaRepository<Negocio, Long> {

    boolean existsByRuc(String ruc);

    boolean existsByRucAndIdNot(String ruc, Long id);
}
