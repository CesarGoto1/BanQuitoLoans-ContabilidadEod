package com.grupob.banquito.contabilidadeod.contabilidad.internal;

import java.util.List;

public record RespuestaAsientoDetalle(RespuestaAsiento asiento, List<RespuestaLineaAsiento> lineas) {
}
