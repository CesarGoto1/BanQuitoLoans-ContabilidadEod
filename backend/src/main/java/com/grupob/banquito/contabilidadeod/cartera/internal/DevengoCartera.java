package com.grupob.banquito.contabilidadeod.cartera.internal;

import java.math.BigDecimal;

public record DevengoCartera(
        int operacionesProcesadas,
        BigDecimal interesReconocido,
        BigDecimal interesCuentasOrden,
        BigDecimal ajustesDevengo) {
}
