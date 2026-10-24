package com.mrtabito.mipaguitov1.configuracion.persistencia;

import com.mrtabito.mipaguitov1.configuracion.dominio.Configuracion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfiguracionRepository extends JpaRepository<Configuracion, Integer> {
}
