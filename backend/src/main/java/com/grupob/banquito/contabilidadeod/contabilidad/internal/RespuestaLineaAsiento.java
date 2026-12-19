package com.grupob.banquito.contabilidadeod.contabilidad.internal;

import java.math.BigDecimal;

public record RespuestaLineaAsiento(Integer numero, String cuentaCodigo, String rubro, BigDecimal debito, BigDecimal credito) {

    public static RespuestaLineaAsiento desde(LineaAsiento linea) {
        return new RespuestaLineaAsiento(linea.getNumero(), linea.getCuentaCodigo(), linea.getRubro(), linea.getDebito(), linea.getCredito());
    }
}
