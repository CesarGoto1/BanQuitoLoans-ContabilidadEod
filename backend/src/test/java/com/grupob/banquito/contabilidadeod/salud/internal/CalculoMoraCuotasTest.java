package com.grupob.banquito.contabilidadeod.salud.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculoMoraCuotasTest {

    private static final LocalDate VENCIMIENTO = LocalDate.of(2026, 11, 30);

    @Test
    void reproduceLaMoraDelEjemploDeReferenciaAlDiaNueve() {
        List<CuotaVencidaCartera> cuotas = List.of(new CuotaVencidaCartera(1, VENCIMIENTO, new BigDecimal("775.41"), new BigDecimal("2.9600")));

        List<MoraCuotaCartera> moras = CalculoMoraCuotas.repartir(cuotas, new BigDecimal("0.3697"));

        assertThat(CalculoMoraCuotas.diasMora(LocalDate.of(2026, 12, 9), cuotas)).isEqualTo(9);
        assertThat(moras).containsExactly(new MoraCuotaCartera(1, new BigDecimal("3.33"), new BigDecimal("0.37")));
        assertThat(CalculoMoraCuotas.total(moras)).isEqualByComparingTo("0.37");
    }

    @Test
    void llegaATresConSetentaAlDiaDiez() {
        List<CuotaVencidaCartera> cuotas = List.of(new CuotaVencidaCartera(1, VENCIMIENTO, new BigDecimal("775.41"), new BigDecimal("3.33")));

        List<MoraCuotaCartera> moras = CalculoMoraCuotas.repartir(cuotas, new BigDecimal("0.3697"));

        assertThat(CalculoMoraCuotas.diasMora(LocalDate.of(2026, 12, 10), cuotas)).isEqualTo(10);
        assertThat(moras.getFirst().moraAcumulada()).isEqualByComparingTo("3.70");
    }

    @Test
    void reparteLaMoraDelDiaSegunElCapitalVencidoDeCadaCuotaYTomaLaMasAntigua() {
        List<CuotaVencidaCartera> cuotas = List.of(
                new CuotaVencidaCartera(1, VENCIMIENTO, new BigDecimal("300.00"), new BigDecimal("1.00")),
                new CuotaVencidaCartera(2, LocalDate.of(2026, 12, 31), new BigDecimal("100.00"), BigDecimal.ZERO),
                new CuotaVencidaCartera(3, LocalDate.of(2027, 1, 31), BigDecimal.ZERO, BigDecimal.ZERO));

        List<MoraCuotaCartera> moras = CalculoMoraCuotas.repartir(cuotas, new BigDecimal("0.4000"));

        assertThat(CalculoMoraCuotas.capitalVencido(cuotas)).isEqualByComparingTo("400.00");
        assertThat(CalculoMoraCuotas.diasMora(LocalDate.of(2027, 2, 1), cuotas)).isEqualTo(63);
        assertThat(moras).containsExactly(
                new MoraCuotaCartera(1, new BigDecimal("1.30"), new BigDecimal("0.30")),
                new MoraCuotaCartera(2, new BigDecimal("0.10"), new BigDecimal("0.10")));
    }

    @Test
    void noAcumulaSinCapitalVencidoNiInteres() {
        List<CuotaVencidaCartera> cuotas = List.of(new CuotaVencidaCartera(1, VENCIMIENTO, BigDecimal.ZERO, BigDecimal.ZERO));

        assertThat(CalculoMoraCuotas.repartir(cuotas, new BigDecimal("0.50"))).isEmpty();
        assertThat(CalculoMoraCuotas.repartir(List.of(new CuotaVencidaCartera(1, VENCIMIENTO, BigDecimal.TEN, BigDecimal.ZERO)),
                BigDecimal.ZERO)).isEmpty();
    }
}
