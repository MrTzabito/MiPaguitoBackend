package com.mrtabito.mipaguitov1.compartido.errores;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

// Todas las respuestas de error salen como {"detail": "..."} o {"detail": {"code": "...", "message": "..."}}
@Slf4j
@RestControllerAdvice
class ManejadorErrores {

    @ExceptionHandler(ErrorNegocio.class)
    ResponseEntity<Map<String, Object>> negocio(ErrorNegocio error) {
        return ResponseEntity.status(error.estado()).body(cuerpo(error));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, Object>> validacion(MethodArgumentNotValidException error) {
        String mensaje = error.getBindingResult().getFieldErrors().isEmpty()
                ? "Revisa los datos enviados."
                : error.getBindingResult().getFieldErrors().get(0).getDefaultMessage();
        return respuesta(HttpStatus.UNPROCESSABLE_ENTITY, mensaje);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, Object>> cuerpoIlegible(HttpMessageNotReadableException error) {
        return respuesta(HttpStatus.UNPROCESSABLE_ENTITY, "Revisa los datos enviados.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Map<String, Object>> sinPermiso(AccessDeniedException error) {
        return respuesta(HttpStatus.FORBIDDEN, "Tu rol no tiene permiso para esta acción.");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String, Object>> inesperado(Exception error) {
        log.error("Error inesperado", error);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado. Inténtalo de nuevo.");
    }

    static Map<String, Object> cuerpo(ErrorNegocio error) {
        Object detalle = error.codigo() == null
                ? error.getMessage()
                : Map.of("code", error.codigo(), "message", error.getMessage());
        return Map.of("detail", detalle);
    }

    private static ResponseEntity<Map<String, Object>> respuesta(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("detail", mensaje));
    }
}
