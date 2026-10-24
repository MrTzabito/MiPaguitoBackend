package com.mrtabito.mipaguitov1.autenticacion.persistencia;

import com.mrtabito.mipaguitov1.autenticacion.dominio.Rol;
import com.mrtabito.mipaguitov1.autenticacion.dominio.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByIdentificador(String identificador);

    boolean existsByIdentificador(String identificador);

    List<Usuario> findByRolOrderByNombreAsc(Rol rol);

    List<Usuario> findByNegocioIdAndRolOrderByNombreAsc(Long negocioId, Rol rol);

    Optional<Usuario> findByNegocioIdAndRol(Long negocioId, Rol rol);

    List<Usuario> findByNegocioId(Long negocioId);

    long countByNegocioIdAndRolAndActivoTrue(Long negocioId, Rol rol);

    Optional<Usuario> findByIdAndNegocioIdAndRol(Long id, Long negocioId, Rol rol);
}
