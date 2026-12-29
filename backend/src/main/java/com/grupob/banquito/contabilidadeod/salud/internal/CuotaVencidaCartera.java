package com.grupob.banquito.contabilidadeod.salud.internal;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CuotaVencidaCartera(
        int numeroCuota,
        LocalDate fechaVencimiento,
        BigDecimal capitalPendiente,
        BigDecimal moraAcumulada) {
}
