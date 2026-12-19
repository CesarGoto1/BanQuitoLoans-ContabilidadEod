package com.grupob.banquito.contabilidadeod.contabilidad;

import java.math.BigDecimal;

public record MovimientoCuenta(String cuentaCodigo, BigDecimal debito, BigDecimal credito) {
}
