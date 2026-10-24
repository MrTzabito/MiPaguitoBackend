package com.mrtabito.mipaguitov1.pagos.persistencia;

import com.mrtabito.mipaguitov1.autenticacion.dominio.Usuario;
import com.mrtabito.mipaguitov1.pagos.dominio.Pago;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    Optional<Pago> findByNegocioIdAndIdExterno(Long negocioId, String idExterno);

    Optional<Pago> findByIdAndNegocioId(Long id, Long negocioId);

    // Filtros opcionales: se usan valores centinela ("todos", "", "%", -1) en vez de null
    @Query("""
            select p from Pago p
            where p.negocio.id = :negocioId
              and p.fecha >= :desde and p.fecha < :hasta
              and (:estado = 'todos'
                   or (:estado = 'pendiente' and p.validadoPor is null)
                   or (:estado = 'validado' and p.validadoPor is not null))
              and (:codigo = '' or p.codigoSeguridad = :codigo)
              and (:monto < 0 or p.monto = :monto)
              and (:nombre = '%' or lower(p.nombrePagador) like :nombre)
            order by p.fecha desc
            """)
    List<Pago> buscar(@Param("negocioId") Long negocioId,
                      @Param("desde") Instant desde,
                      @Param("hasta") Instant hasta,
                      @Param("estado") String estado,
                      @Param("codigo") String codigo,
                      @Param("monto") BigDecimal monto,
                      @Param("nombre") String nombre,
                      Pageable limite);

    List<Pago> findByNegocioIdAndDiaLocalAndCodigoSeguridadOrderByFechaDesc(Long negocioId, LocalDate diaLocal,
                                                                             String codigoSeguridad);

    // La validación es condicional: solo cambia la fila si nadie la validó antes
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Pago p set p.validadoPor = :usuario, p.validadoEl = :ahora
            where p.id = :id and p.negocio.id = :negocioId and p.validadoPor is null
            """)
    int validar(@Param("id") Long id,
                @Param("negocioId") Long negocioId,
                @Param("usuario") Usuario usuario,
                @Param("ahora") Instant ahora);

    List<Pago> findByValidadoPorIdAndDiaLocalOrderByValidadoElDesc(Long usuarioId, LocalDate diaLocal);

    Optional<Pago> findByIdAndValidadoPorIdAndDiaLocal(Long id, Long usuarioId, LocalDate diaLocal);
}
