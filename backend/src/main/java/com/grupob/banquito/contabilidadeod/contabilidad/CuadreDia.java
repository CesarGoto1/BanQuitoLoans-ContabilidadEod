package com.grupob.banquito.contabilidadeod.contabilidad;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CuadreDia(
        LocalDate fecha,
        BigDecimal totalDebito,
        BigDecimal totalCredito,
        boolean cuadrado,
        List<MovimientoCuenta> cuentas) {
}
