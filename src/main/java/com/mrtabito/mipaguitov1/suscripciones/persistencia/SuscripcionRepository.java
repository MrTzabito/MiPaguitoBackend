package com.mrtabito.mipaguitov1.suscripciones.persistencia;

import com.mrtabito.mipaguitov1.suscripciones.dominio.Suscripcion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SuscripcionRepository extends JpaRepository<Suscripcion, Long> {

    Optional<Suscripcion> findFirstByNegocioIdOrderByFinDesc(Long negocioId);

    List<Suscripcion> findByNegocioIdOrderByInicioDesc(Long negocioId);

    @Query("select count(distinct s.negocio.id) from Suscripcion s where s.plan.id = :planId and s.fin > :hoy")
    long countVigentesDePlan(@Param("planId") Long planId, @Param("hoy") LocalDate hoy);
}
