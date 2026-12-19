package com.grupob.banquito.contabilidadeod.contabilidad;

import java.math.BigDecimal;

public record ResultadoAsiento(
        Integer idAsiento,
        TipoAsiento tipoAsiento,
        BigDecimal totalDebito,
        BigDecimal totalCredito,
        boolean repetido) {
}
