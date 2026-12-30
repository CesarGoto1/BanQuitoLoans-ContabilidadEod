package com.grupob.banquito.contabilidadeod.contabilidad;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SolucionSaludContable(
        String clave,
        Integer idOperacion,
        String numeroOperacion,
        LocalDate fecha,
        String descripcion,
        EstadoCartera estadoAnterior,
        BigDecimal capitalAnterior,
        BigDecimal interes,
        BigDecimal mora,
        BigDecimal seguro) {
}
