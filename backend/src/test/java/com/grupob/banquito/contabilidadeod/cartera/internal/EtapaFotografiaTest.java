package com.grupob.banquito.contabilidadeod.cartera.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.ResultadoEtapa;
import com.grupob.banquito.contabilidadeod.contabilidad.AsientoService;
import com.grupob.banquito.contabilidadeod.contabilidad.CodigoCuenta;
import com.grupob.banquito.contabilidadeod.contabilidad.CuadreDia;
import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import com.grupob.banquito.contabilidadeod.provision.ConsultaProvisiones;
import com.grupob.banquito.contabilidadeod.salud.ClasificacionCarteraService;
import com.grupob.banquito.contabilidadeod.salud.OperacionClasificada;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EtapaFotografiaTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 11, 3);
    private static final ContextoEtapa CONTEXTO = new ContextoEtapa(5, FECHA, "1799999901");

    private final ConsultaGestionCartera consultaGestionCartera = mock(ConsultaGestionCartera.class);
    private final AsientoService asientoService = mock(AsientoService.class);
    private final ClasificacionCarteraService clasificacionCarteraService = mock(ClasificacionCarteraService.class);
    private final ConsultaProvisiones consultaProvisiones = mock(ConsultaProvisiones.class);
    private final EtapaFotografia etapa = new EtapaFotografia(consultaGestionCartera, asientoService, clasificacionCarteraService,
            consultaProvisiones);

    @Test
    void enviaACarteraElTramoYLaProvisionDeCadaOperacion() {
        when(asientoService.obtenerCuadre(FECHA)).thenReturn(cuadre(true));
        when(asientoService.obtenerSaldo(CodigoCuenta.PROVISIONES_CARTERA, FECHA)).thenReturn(new BigDecimal("-589.05"));
        when(consultaProvisiones.provisionesPorOperacion(FECHA)).thenReturn(Map.of(1, new BigDecimal("92.25"), 2, new BigDecimal("496.80")));
        when(clasificacionCarteraService.listar(FECHA, "1799999901")).thenReturn(List.of(
                clasificada(1, EstadoCartera.POR_VENCER, "AL_DIA"), clasificada(2, EstadoCartera.VENCIDA, "MORA_1")));
        when(consultaGestionCartera.registrarFotografia(any(), any(), anyString())).thenReturn(new ResultadoFotografia(2, false));
        when(consultaGestionCartera.obtenerCorte("1799999901")).thenReturn(List.of());

        ResultadoEtapa resultado = etapa.ejecutar(CONTEXTO);

        verify(consultaGestionCartera).registrarFotografia(FECHA, List.of(
                new TramoFotografia(1, "AL_DIA", new BigDecimal("92.25")),
                new TramoFotografia(2, "MORA_1", new BigDecimal("496.80"))), "1799999901");
        assertThat(resultado.resumen()).contains("fotografía de 2 operaciones").contains("provisiones constituidas USD 589.05");
    }

    @Test
    void noTomaLaFotografiaSiLaContabilidadNoCuadra() {
        when(asientoService.obtenerCuadre(FECHA)).thenReturn(cuadre(false));

        assertThatThrownBy(() -> etapa.ejecutar(CONTEXTO)).isInstanceOf(IllegalStateException.class);
        verify(consultaGestionCartera, never()).registrarFotografia(any(), any(), anyString());
    }

    private CuadreDia cuadre(boolean cuadrado) {
        return new CuadreDia(FECHA, BigDecimal.TEN, cuadrado ? BigDecimal.TEN : BigDecimal.ONE, cuadrado, List.of());
    }

    private OperacionClasificada clasificada(int id, EstadoCartera estado, String tramo) {
        return new OperacionClasificada(id, "OP-2026-00000" + id, estado, tramo, 0, new BigDecimal("1000.00"), new BigDecimal("0.01"));
    }
}
