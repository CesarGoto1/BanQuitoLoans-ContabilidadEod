package com.grupob.banquito.contabilidadeod.salud.internal;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

final class CalculoMoraCuotas {

    private CalculoMoraCuotas() {
    }

    static int diasMora(LocalDate fecha, List<CuotaVencidaCartera> cuotas) {
        return cuotas.stream()
                .map(CuotaVencidaCartera::fechaVencimiento)
                .min(Comparator.naturalOrder())
                .map(vencimiento -> (int) ChronoUnit.DAYS.between(vencimiento, fecha))
                .orElse(0);
    }

    static BigDecimal capitalVencido(List<CuotaVencidaCartera> cuotas) {
        return cuotas.stream()
                .map(CuotaVencidaCartera::capitalPendiente)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    static List<MoraCuotaCartera> repartir(List<CuotaVencidaCartera> cuotas, BigDecimal interesMoraDia) {
        BigDecimal capital = capitalVencido(cuotas);
        if (capital.signum() <= 0 || interesMoraDia == null || interesMoraDia.signum() <= 0) {
            return List.of();
        }
        return cuotas.stream()
                .filter(cuota -> cuota.capitalPendiente().signum() > 0)
                .map(cuota -> {
                    BigDecimal moraDia = interesMoraDia.multiply(cuota.capitalPendiente())
                            .divide(capital, 2, RoundingMode.HALF_UP);
                    BigDecimal anterior = cuota.moraAcumulada().setScale(2, RoundingMode.HALF_UP);
                    return new MoraCuotaCartera(cuota.numeroCuota(), anterior.add(moraDia), moraDia);
                })
                .toList();
    }

    static BigDecimal total(List<MoraCuotaCartera> moras) {
        return moras.stream()
                .map(MoraCuotaCartera::moraDia)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
