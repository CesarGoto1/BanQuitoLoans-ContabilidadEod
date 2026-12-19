package com.grupob.banquito.contabilidadeod.salud.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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

class EtapaClasificacionTest {

    private static final LocalDate FECHA = LocalDate.of(2027, 5, 29);

    private final ConsultaSaludCrediticia consultaSaludCrediticia = mock(ConsultaSaludCrediticia.class);
    private final MovimientoContableService movimientoContableService = mock(MovimientoContableService.class);
    private final EtapaClasificacion etapa = new EtapaClasificacion(consultaSaludCrediticia, movimientoContableService);

    @Test
    void registraUnAsientoPorCadaCambioYCuentaLosCastigos() {
        when(consultaSaludCrediticia.ejecutarEtapa(TipoEtapa.CLASIFICACION, FECHA, "sistema")).thenReturn(new ResultadoEtapaSalud(3,
                BigDecimal.ZERO, BigDecimal.ZERO, List.of(
                        new CambioClasificacion(2, "OP-2026-000002", EstadoCartera.VENCIDA, EstadoCartera.EN_LITIGIO, 91, new BigDecimal("9224.59")),
                        new CambioClasificacion(3, "OP-2026-000003", EstadoCartera.EN_LITIGIO, EstadoCartera.CASTIGADA, 181, new BigDecimal("5000.00")))));
        ResultadoAsiento asiento = new ResultadoAsiento(1, TipoAsiento.RECLASIFICACION, BigDecimal.ONE, BigDecimal.ONE, false);
        when(movimientoContableService.registrarCambioEstado(any(), any(), any(), any(), any(), any(), anyString())).thenReturn(List.of(asiento));
        ResultadoEtapa resultado = etapa.ejecutar(new ContextoEtapa(9, FECHA, "sistema"));
        verify(movimientoContableService).registrarCambioEstado(eq(FECHA), eq(9), eq(3), eq(EstadoCartera.EN_LITIGIO),
                eq(EstadoCartera.CASTIGADA), eq(new BigDecimal("5000.00")), eq("sistema"));
        assertThat(resultado.servicio()).isEqualTo("SaludCrediticia");
        assertThat(resultado.resumen()).contains("cambios de estado: 2").contains("castigos: 1");
    }
}
