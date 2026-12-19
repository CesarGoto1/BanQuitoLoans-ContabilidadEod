package com.grupob.banquito.contabilidadeod.cartera.internal;

import java.math.BigDecimal;

public record CorteCartera(String estadoCartera, int operaciones, BigDecimal saldoCapital) {
}
