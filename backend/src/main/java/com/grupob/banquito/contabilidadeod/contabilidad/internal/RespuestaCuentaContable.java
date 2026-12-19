package com.grupob.banquito.contabilidadeod.contabilidad.internal;

public record RespuestaCuentaContable(String codigo, String nombre, TipoCuenta tipo, NaturalezaCuenta naturaleza) {

    public static RespuestaCuentaContable desde(CuentaContable cuenta) {
        return new RespuestaCuentaContable(cuenta.getCodigo(), cuenta.getNombre(), cuenta.getTipo(), cuenta.getNaturaleza());
    }
}
