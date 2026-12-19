package com.grupob.banquito.contabilidadeod.contabilidad.internal;

import java.math.BigDecimal;

public record TotalCuenta(String cuentaCodigo, BigDecimal debito, BigDecimal credito) {
}
