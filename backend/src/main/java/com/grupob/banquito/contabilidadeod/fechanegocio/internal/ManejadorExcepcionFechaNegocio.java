package com.grupob.banquito.contabilidadeod.fechanegocio.internal;

import com.grupob.banquito.contabilidadeod.fechanegocio.FechaNegocioNoDisponibleException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.grupob.banquito.contabilidadeod.fechanegocio")
public class ManejadorExcepcionFechaNegocio {

    @ExceptionHandler(FechaNegocioNoDisponibleException.class)
    public ProblemDetail manejarNoDisponible(FechaNegocioNoDisponibleException excepcion) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, excepcion.getMessage());
        problema.setTitle("Fecha de negocio no disponible");
        return problema;
    }
}
