package com.grupob.banquito.contabilidadeod.cierre.internal;

import com.grupob.banquito.contabilidadeod.fechanegocio.FechaNegocioNoDisponibleException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.grupob.banquito.contabilidadeod.cierre")
public class ManejadorExcepcionCierre {

    @ExceptionHandler(CierreNoPermitidoException.class)
    public ProblemDetail manejarNoPermitido(CierreNoPermitidoException excepcion) {
        return problema(HttpStatus.CONFLICT, "No se puede ejecutar el cierre", excepcion.getMessage());
    }

    @ExceptionHandler(CierreNoEncontradoException.class)
    public ProblemDetail manejarNoEncontrado(CierreNoEncontradoException excepcion) {
        return problema(HttpStatus.NOT_FOUND, "Cierre no encontrado", excepcion.getMessage());
    }

    @ExceptionHandler(FechaNegocioNoDisponibleException.class)
    public ProblemDetail manejarFechaNoDisponible(FechaNegocioNoDisponibleException excepcion) {
        return problema(HttpStatus.SERVICE_UNAVAILABLE, "Fecha de negocio no disponible", excepcion.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail manejarTipoInvalido(MethodArgumentTypeMismatchException excepcion) {
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", "El valor de " + excepcion.getName() + " no es válido.");
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ProblemDetail manejarCabeceraFaltante(MissingRequestHeaderException excepcion) {
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", "Falta la cabecera " + excepcion.getHeaderName() + ".");
    }

    private ProblemDetail problema(HttpStatus estado, String titulo, String detalle) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setTitle(titulo);
        return problema;
    }
}
