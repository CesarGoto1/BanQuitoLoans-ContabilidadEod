package com.grupob.banquito.contabilidadeod.contabilidad.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grupob.banquito.contabilidadeod.contabilidad.AsientoInvalidoException;
import com.grupob.banquito.contabilidadeod.contabilidad.AsientoNuevo;
import com.grupob.banquito.contabilidadeod.contabilidad.AsientoService;
import com.grupob.banquito.contabilidadeod.contabilidad.CodigoCuenta;
import com.grupob.banquito.contabilidadeod.contabilidad.DesembolsoContable;
import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import com.grupob.banquito.contabilidadeod.contabilidad.LineaNueva;
import com.grupob.banquito.contabilidadeod.contabilidad.PagoContable;
import com.grupob.banquito.contabilidadeod.contabilidad.ResultadoAsiento;
import com.grupob.banquito.contabilidadeod.contabilidad.SolucionSaludContable;
import com.grupob.banquito.contabilidadeod.contabilidad.TipoAsiento;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class MovimientoContableServiceImplTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 12, 10);

    private final AsientoService asientoService = mock(AsientoService.class);
    private final MovimientoContableServiceImpl movimientoContableService = new MovimientoContableServiceImpl(asientoService);

    @BeforeEach
    void preparar() {
        when(asientoService.registrar(any(), anyString())).thenReturn(new ResultadoAsiento(1, TipoAsiento.PAGO, BigDecimal.ONE, BigDecimal.ONE, false));
    }

    @Test
    void elDesembolsoSeparaElMontoNetoYLaContribucionSolca() {
        movimientoContableService.registrarDesembolso(new DesembolsoContable(1, "OP-2026-000001", LocalDate.of(2026, 10, 31),
                new BigDecimal("10000.00"), new BigDecimal("9950.00"), new BigDecimal("50.00")), "1799999901");
        AsientoNuevo asiento = capturar();
        assertThat(asiento.claveIdempotencia()).isEqualTo("DES-OP-2026-000001");
        assertThat(asiento.lineas()).containsExactly(
                LineaNueva.debito(CodigoCuenta.CARTERA_POR_VENCER, "CAPITAL", new BigDecimal("10000.00")),
                LineaNueva.credito(CodigoCuenta.CUENTA_CLIENTE, "NETO", new BigDecimal("9950.00")),
                LineaNueva.credito(CodigoCuenta.SOLCA_POR_PAGAR, "SOLCA", new BigDecimal("50.00")));
    }

    @Test
    void rechazaUnDesembolsoCuyoNetoMasSolcaNoEsElMonto() {
        assertThatThrownBy(() -> movimientoContableService.registrarDesembolso(new DesembolsoContable(1, "OP-2026-000001", FECHA,
                new BigDecimal("10000.00"), new BigDecimal("9900.00"), new BigDecimal("50.00")), "1799999901"))
                .isInstanceOf(AsientoInvalidoException.class);
        verify(asientoService, never()).registrar(any(), anyString());
    }

    @Test
    void elPagoDeUnaOperacionVencidaAcreditaLaCarteraVencidaYElSeguroComoPasivo() {
        movimientoContableService.registrarPago(new PagoContable("c0b1", 1, "OP-2026-000001", FECHA, EstadoCartera.VENCIDA,
                new BigDecimal("775.41"), new BigDecimal("130.03"), new BigDecimal("3.33"), new BigDecimal("6.00"), false), "sistema");
        AsientoNuevo asiento = capturar();
        assertThat(asiento.tipoAsiento()).isEqualTo(TipoAsiento.PAGO);
        assertThat(asiento.lineas()).contains(
                LineaNueva.debito(CodigoCuenta.RECAUDACIONES_POR_APLICAR, "PAGO", new BigDecimal("914.77")),
                LineaNueva.credito(CodigoCuenta.CARTERA_VENCIDA, "CAPITAL", new BigDecimal("775.41")),
                LineaNueva.credito(CodigoCuenta.SEGUROS_POR_PAGAR, "SEGURO", new BigDecimal("6.00")));
    }

    @Test
    void laRecuperacionNuncaLlevaElSeguroAIngresos() {
        movimientoContableService.registrarPago(new PagoContable("r1", 9, "OP-2026-000009", FECHA, EstadoCartera.CASTIGADA,
                new BigDecimal("100.00"), new BigDecimal("10.00"), BigDecimal.ZERO, new BigDecimal("6.00"), true), "sistema");
        AsientoNuevo asiento = capturar();
        assertThat(asiento.tipoAsiento()).isEqualTo(TipoAsiento.RECUPERACION);
        assertThat(asiento.lineas()).contains(
                LineaNueva.credito(CodigoCuenta.INGRESOS_RECUPERACIONES, "RECUPERACION", new BigDecimal("110.00")),
                LineaNueva.credito(CodigoCuenta.SEGUROS_POR_PAGAR, "SEGURO", new BigDecimal("6.00")));
    }

    @Test
    void elDevengoSeparaIngresosCuentasDeOrdenYAjusteNegativo() {
        List<ResultadoAsiento> asientos = movimientoContableService.registrarDevengo(FECHA, 4, new BigDecimal("8.6690"),
                new BigDecimal("2.1673"), new BigDecimal("-0.04"), "sistema");
        assertThat(asientos).hasSize(3);
        ArgumentCaptor<AsientoNuevo> captor = ArgumentCaptor.forClass(AsientoNuevo.class);
        verify(asientoService, times(3)).registrar(captor.capture(), anyString());
        assertThat(captor.getAllValues().get(1).lineas().get(0).cuenta()).isEqualTo(CodigoCuenta.INTERESES_EN_SUSPENSO);
        AsientoNuevo ajuste = captor.getAllValues().get(2);
        assertThat(ajuste.lineas()).containsExactly(
                LineaNueva.debito(CodigoCuenta.INGRESOS_INTERESES, "AJUSTE", new BigDecimal("0.04")),
                LineaNueva.credito(CodigoCuenta.INTERESES_POR_COBRAR, "AJUSTE", new BigDecimal("0.04")));
    }

    @Test
    void sinMontosNoRegistraAsientosDeMora() {
        assertThat(movimientoContableService.registrarMora(FECHA, 4, BigDecimal.ZERO, BigDecimal.ZERO, "sistema")).isEmpty();
        verify(asientoService, never()).registrar(any(), anyString());
    }

    @Test
    void elPasoAVencidaReclasificaElSaldo() {
        movimientoContableService.registrarCambioEstado(FECHA, 4, 2, EstadoCartera.POR_VENCER, EstadoCartera.VENCIDA,
                new BigDecimal("9224.59"), "sistema");
        AsientoNuevo asiento = capturar();
        assertThat(asiento.tipoAsiento()).isEqualTo(TipoAsiento.RECLASIFICACION);
        assertThat(asiento.lineas()).containsExactly(
                LineaNueva.debito(CodigoCuenta.CARTERA_VENCIDA, "CAPITAL", new BigDecimal("9224.59")),
                LineaNueva.credito(CodigoCuenta.CARTERA_POR_VENCER, "CAPITAL", new BigDecimal("9224.59")));
    }

    @Test
    void elCastigoUsaLaProvisionYPasaElSaldoACuentasDeOrden() {
        List<ResultadoAsiento> asientos = movimientoContableService.registrarCambioEstado(FECHA, 4, 3, EstadoCartera.EN_LITIGIO,
                EstadoCartera.CASTIGADA, new BigDecimal("5000.00"), "sistema");
        assertThat(asientos).hasSize(2);
        ArgumentCaptor<AsientoNuevo> captor = ArgumentCaptor.forClass(AsientoNuevo.class);
        verify(asientoService, times(2)).registrar(captor.capture(), anyString());
        assertThat(captor.getAllValues().get(0).lineas()).containsExactly(
                LineaNueva.debito(CodigoCuenta.PROVISIONES_CARTERA, "CAPITAL", new BigDecimal("5000.00")),
                LineaNueva.credito(CodigoCuenta.CARTERA_EN_LITIGIO, "CAPITAL", new BigDecimal("5000.00")));
        assertThat(captor.getAllValues().get(1).lineas().get(0).cuenta()).isEqualTo(CodigoCuenta.CARTERA_CASTIGADA);
    }

    @Test
    void laCancelacionNoGeneraReclasificacion() {
        assertThat(movimientoContableService.registrarCambioEstado(FECHA, 4, 2, EstadoCartera.VENCIDA, EstadoCartera.CANCELADA,
                BigDecimal.TEN, "sistema")).isEmpty();
    }

    @Test
    void laSolucionDeSaludPasaLosCargosVencidosACarteraPorVencer() {
        movimientoContableService.registrarSolucionSalud(solucion(EstadoCartera.VENCIDA), "1799999901");
        AsientoNuevo asiento = capturar();
        assertThat(asiento.tipoAsiento()).isEqualTo(TipoAsiento.RECLASIFICACION);
        assertThat(asiento.claveIdempotencia()).isEqualTo("REF-OP-2026-800105");
        assertThat(asiento.lineas()).containsExactly(
                LineaNueva.debito(CodigoCuenta.CARTERA_POR_VENCER, "CAPITAL", new BigDecimal("10138.36")),
                LineaNueva.credito(CodigoCuenta.CARTERA_VENCIDA, "CAPITAL", new BigDecimal("10000.00")),
                LineaNueva.credito(CodigoCuenta.INTERESES_POR_COBRAR, "INTERES", new BigDecimal("130.03")),
                LineaNueva.credito(CodigoCuenta.INTERESES_MORA_POR_COBRAR, "MORA", new BigDecimal("2.33")),
                LineaNueva.credito(CodigoCuenta.SEGUROS_POR_PAGAR, "SEGURO", new BigDecimal("6.00")));
    }

    @Test
    void unaOperacionCastigadaNoAdmiteSolucionDeSalud() {
        assertThatThrownBy(() -> movimientoContableService.registrarSolucionSalud(solucion(EstadoCartera.CASTIGADA), "1799999901"))
                .isInstanceOf(AsientoInvalidoException.class);
        verify(asientoService, never()).registrar(any(), anyString());
    }

    private SolucionSaludContable solucion(EstadoCartera estadoAnterior) {
        return new SolucionSaludContable("REF-OP-2026-800105", 2, "OP-2026-800105", FECHA, "Refinanciamiento", estadoAnterior,
                new BigDecimal("10000.00"), new BigDecimal("130.03"), new BigDecimal("2.33"), new BigDecimal("6.00"));
    }

    private AsientoNuevo capturar() {
        ArgumentCaptor<AsientoNuevo> captor = ArgumentCaptor.forClass(AsientoNuevo.class);
        verify(asientoService).registrar(captor.capture(), anyString());
        return captor.getValue();
    }
}
