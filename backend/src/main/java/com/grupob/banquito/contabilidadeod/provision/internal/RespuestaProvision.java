package com.grupob.banquito.contabilidadeod.provision.internal;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RespuestaProvision(
        Integer idOperacion,
        LocalDate fechaNegocio,
        BigDecimal saldoBase,
        BigDecimal porcentaje,
        BigDecimal provision,
        BigDecimal variacion) {

    public static RespuestaProvision desde(ProvisionCartera provision) {
        return new RespuestaProvision(provision.getIdOperacion(), provision.getFechaNegocio(), provision.getSaldoBase(),
                provision.getPorcentaje(), provision.getProvision(), provision.getVariacion());
    }
}
