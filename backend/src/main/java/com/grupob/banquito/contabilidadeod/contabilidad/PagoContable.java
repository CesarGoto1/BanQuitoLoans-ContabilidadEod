package com.grupob.banquito.contabilidadeod.contabilidad;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PagoContable(
        String clavePago,
        Integer idOperacion,
        String numeroOperacion,
        LocalDate fecha,
        EstadoCartera estadoCartera,
        BigDecimal capital,
        BigDecimal interes,
        BigDecimal mora,
        BigDecimal seguro,
        boolean esRecuperacion) {
}
