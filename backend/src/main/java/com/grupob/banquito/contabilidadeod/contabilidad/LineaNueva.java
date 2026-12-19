package com.grupob.banquito.contabilidadeod.contabilidad;

import java.math.BigDecimal;

public record LineaNueva(CodigoCuenta cuenta, String rubro, BigDecimal debito, BigDecimal credito) {

    public static LineaNueva debito(CodigoCuenta cuenta, String rubro, BigDecimal valor) {
        return new LineaNueva(cuenta, rubro, valor, BigDecimal.ZERO);
    }

    public static LineaNueva credito(CodigoCuenta cuenta, String rubro, BigDecimal valor) {
        return new LineaNueva(cuenta, rubro, BigDecimal.ZERO, valor);
    }
}
