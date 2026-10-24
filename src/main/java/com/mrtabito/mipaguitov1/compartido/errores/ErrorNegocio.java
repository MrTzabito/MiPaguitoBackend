package com.mrtabito.mipaguitov1.compartido.errores;

import org.springframework.http.HttpStatus;

// Error que el API devuelve tal cual: estado HTTP, código de negocio opcional y mensaje para el usuario
public class ErrorNegocio extends RuntimeException {

    private final HttpStatus estado;
    private final String codigo;

    public ErrorNegocio(HttpStatus estado, String mensaje) {
        this(estado, null, mensaje);
    }

    public ErrorNegocio(HttpStatus estado, String codigo, String mensaje) {
        super(mensaje);
        this.estado = estado;
        this.codigo = codigo;
    }

    public HttpStatus estado() {
        return estado;
    }

    public String codigo() {
        return codigo;
    }
}
