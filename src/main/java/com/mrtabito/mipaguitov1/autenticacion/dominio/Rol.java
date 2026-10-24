package com.mrtabito.mipaguitov1.autenticacion.dominio;

// Rol de cada cuenta. Los nombres coinciden con los valores de la columna "rol" en la base
// admin: la plataforma. titular: dueño del negocio. trabajador: atiende y valida pagos
public enum Rol {
    admin,
    titular,
    trabajador
}
