package com.mrtabito.mipaguitov1.compartido.errores;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;

import java.io.IOException;

// Escribe directamente un error en filtros y puntos de entrada de seguridad, donde no llega el advice de MVC
public final class RespuestaError {

    private RespuestaError() {
    }

    public static void escribir(HttpServletResponse respuesta, HttpStatus estado, String codigo, String mensaje)
            throws IOException {
        String detalle = codigo == null
                ? "\"" + escapar(mensaje) + "\""
                : "{\"code\":\"" + escapar(codigo) + "\",\"message\":\"" + escapar(mensaje) + "\"}";
        respuesta.setStatus(estado.value());
        respuesta.setContentType("application/json");
        respuesta.setCharacterEncoding("UTF-8");
        respuesta.getWriter().write("{\"detail\":" + detalle + "}");
    }

    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
