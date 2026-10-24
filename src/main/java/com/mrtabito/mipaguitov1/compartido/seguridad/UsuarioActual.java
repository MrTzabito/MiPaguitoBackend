package com.mrtabito.mipaguitov1.compartido.seguridad;

import com.mrtabito.mipaguitov1.autenticacion.dominio.Rol;

// Identidad de una petición ya verificada. Toda consulta de titular o trabajador filtra por negocioId
public record UsuarioActual(Long id, Rol rol, Long negocioId) {
}
