package com.grupob.banquito.contabilidadeod.salud.internal;

import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import java.math.BigDecimal;

public record OperacionCartera(
        Integer idOperacion,
        String numeroOperacion,
        EstadoCartera estadoCartera,
        int diasMora,
        BigDecimal saldoCapital,
        BigDecimal tasaNominal) {
}
