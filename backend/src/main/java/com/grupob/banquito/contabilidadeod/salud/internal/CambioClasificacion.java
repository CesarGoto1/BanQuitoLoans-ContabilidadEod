package com.grupob.banquito.contabilidadeod.salud.internal;

import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import java.math.BigDecimal;

public record CambioClasificacion(
        Integer idOperacion,
        String numeroOperacion,
        EstadoCartera estadoAnterior,
        EstadoCartera estadoNuevo,
        Integer diasMora,
        BigDecimal saldoCapital) {
}
