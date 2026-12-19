package com.grupob.banquito.contabilidadeod.salud.internal;

import java.math.BigDecimal;
import java.util.List;

public record ResultadoEtapaSalud(
        int operacionesProcesadas,
        BigDecimal moraReconocida,
        BigDecimal moraCuentasOrden,
        List<CambioClasificacion> cambios) {
}
