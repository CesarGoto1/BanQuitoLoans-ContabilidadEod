package com.grupob.banquito.contabilidadeod.recaudacion.internal;

import java.math.BigDecimal;

public record ResultadoRecaudacion(
        int archivosProcesados,
        int registrosProcesados,
        int pagosAplicados,
        BigDecimal montoAplicado,
        BigDecimal montoRechazado) {
}
