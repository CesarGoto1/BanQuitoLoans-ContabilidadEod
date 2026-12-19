package com.grupob.banquito.contabilidadeod.contabilidad;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DesembolsoContable(
        Integer idOperacion,
        String numeroOperacion,
        LocalDate fecha,
        BigDecimal montoAprobado,
        BigDecimal montoNeto,
        BigDecimal contribucionSolca) {
}
