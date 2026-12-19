package com.grupob.banquito.contabilidadeod.salud;

import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import java.math.BigDecimal;

public record OperacionClasificada(
        Integer idOperacion,
        String numeroOperacion,
        EstadoCartera estadoCartera,
        String codigoTramo,
        Integer diasMora,
        BigDecimal saldoCapital,
        BigDecimal porcentajeProvision) {
}
