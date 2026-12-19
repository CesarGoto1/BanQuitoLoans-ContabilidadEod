package com.grupob.banquito.contabilidadeod.provision.internal;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ResultadoProvision(
        LocalDate fechaNegocio,
        int operacionesProvisionadas,
        BigDecimal provisionTotal,
        BigDecimal variacionTotal,
        Integer idAsiento) {
}
