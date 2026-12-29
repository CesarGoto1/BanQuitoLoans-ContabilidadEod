package com.grupob.banquito.contabilidadeod.salud.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.ResultadoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import com.grupob.banquito.contabilidadeod.contabilidad.MovimientoContableService;
import com.grupob.banquito.contabilidadeod.contabilidad.ResultadoAsiento;
import com.grupob.banquito.contabilidadeod.contabilidad.TipoAsiento;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class EtapaMoraTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 12, 1);

    private final ConsultaSaludCrediticia consultaSaludCrediticia = mock(ConsultaSaludCrediticia.class);
    private final MovimientoContableService movimientoContableService = mock(MovimientoContableService.class);
    private final EtapaMora etapa = new EtapaMora(consultaSaludCrediticia, movimientoContableService);

    @Test
    void registraLaMoraDelDiaYReclasificaLasOperacionesQueEntranEnMora() {
        when(consultaSaludCrediticia.ejecutarEtapa(TipoEtapa.MORA, FECHA, "sistema")).thenReturn(new ResultadoEtapaSalud(2,
                new BigDecimal("0.37"), new BigDecimal("1.18"), List.of(
                        new CambioClasificacion(7, "OP-2026-000007", EstadoCartera.POR_VENCER, EstadoCartera.VENCIDA, 1,
                                new BigDecimal("9224.59")))));
        ResultadoAsiento asiento = new ResultadoAsiento(1, TipoAsiento.MORA, BigDecimal.ONE, BigDecimal.ONE, false);
        when(movimientoContableService.registrarMora(any(), any(), any(), any(), anyString())).thenReturn(List.of(asiento, asiento));
        when(movimientoContableService.registrarCambioEstado(any(), any(), any(), any(), any(), any(), anyString())).thenReturn(List.of(asiento));

        ResultadoEtapa resultado = etapa.ejecutar(new ContextoEtapa(4, FECHA, "sistema"));

        verify(movimientoContableService).registrarMora(FECHA, 4, new BigDecimal("0.37"), new BigDecimal("1.18"), "sistema");
        verify(movimientoContableService).registrarCambioEstado(FECHA, 4, 7, EstadoCartera.POR_VENCER, EstadoCartera.VENCIDA,
                new BigDecimal("9224.59"), "sistema");
        assertThat(resultado.resumen()).contains("Operaciones con mora: 2").contains("pasan a vencida: 1")
                .contains("asientos registrados: 3");
    }
}
