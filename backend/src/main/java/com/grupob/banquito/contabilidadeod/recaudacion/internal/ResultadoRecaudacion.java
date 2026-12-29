package com.grupob.banquito.contabilidadeod.recaudacion.internal;

import java.math.BigDecimal;

public record ResultadoRecaudacion(
        String nombreArchivo,
        String estado,
        String codigoError,
        int aceptados,
        int rechazados,
        int duplicados,
        BigDecimal montoTotal) {
}
