package com.grupob.banquito.contabilidadeod.contabilidad.internal;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.grupob.banquito.contabilidadeod.contabilidad")
public class ManejadorExcepcionContabilidad {

    @ExceptionHandler(AsientoNoEncontradoException.class)
    public ProblemDetail manejarNoEncontrado(AsientoNoEncontradoException excepcion) {
        return problema(HttpStatus.NOT_FOUND, "Asiento no encontrado", excepcion.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail manejarTipoInvalido(MethodArgumentTypeMismatchException excepcion) {
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", "El valor de " + excepcion.getName() + " no es válido.");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ProblemDetail manejarParametroFaltante(MissingServletRequestParameterException excepcion) {
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", "Falta el parámetro " + excepcion.getParameterName() + ".");
    }

    private ProblemDetail problema(HttpStatus estado, String titulo, String detalle) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setTitle(titulo);
        return problema;
    }
}
