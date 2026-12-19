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
import com.grupob.banquito.contabilidadeod.contabilidad.CodigoCuenta;
import com.grupob.banquito.contabilidadeod.contabilidad.LineaNueva;
import com.grupob.banquito.contabilidadeod.contabilidad.ResultadoAsiento;
import com.grupob.banquito.contabilidadeod.contabilidad.TipoAsiento;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AsientoServiceImplTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 10, 31);

    private final AsientoContableRepository asientoContableRepository = mock(AsientoContableRepository.class);
    private final LineaAsientoRepository lineaAsientoRepository = mock(LineaAsientoRepository.class);
    private final CuentaContableRepository cuentaContableRepository = mock(CuentaContableRepository.class);
    private final AsientoServiceImpl asientoService =
            new AsientoServiceImpl(asientoContableRepository, lineaAsientoRepository, cuentaContableRepository);

    @BeforeEach
    void preparar() {
        when(asientoContableRepository.findByClaveIdempotencia(anyString())).thenReturn(Optional.empty());
        when(cuentaContableRepository.existsByCodigo(anyString())).thenReturn(true);
        when(asientoContableRepository.save(any())).thenAnswer(invocacion -> {
            AsientoContable asiento = invocacion.getArgument(0);
            asiento.setIdAsiento(7);
            return asiento;
        });
        when(lineaAsientoRepository.save(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void guardaLasLineasNumeradasRedondeadasYSinValoresEnCero() {
        ResultadoAsiento resultado = asientoService.registrar(asiento(
                LineaNueva.debito(CodigoCuenta.INTERESES_POR_COBRAR, "INTERES", new BigDecimal("8.6690")),
                LineaNueva.credito(CodigoCuenta.INGRESOS_INTERESES, "INTERES", new BigDecimal("8.6690")),
                LineaNueva.credito(CodigoCuenta.SEGUROS_POR_PAGAR, "SEGURO", BigDecimal.ZERO)), "1799999901");
        ArgumentCaptor<LineaAsiento> lineas = ArgumentCaptor.forClass(LineaAsiento.class);
        verify(lineaAsientoRepository, times(2)).save(lineas.capture());
        assertThat(lineas.getAllValues()).extracting(LineaAsiento::getNumero).containsExactly(1, 2);
        assertThat(lineas.getAllValues().get(0).getDebito()).isEqualByComparingTo("8.67");
        assertThat(resultado.totalDebito()).isEqualByComparingTo("8.67");
        assertThat(resultado.repetido()).isFalse();
    }

    @Test
    void rechazaUnAsientoQueNoCuadra() {
        assertThatThrownBy(() -> asientoService.registrar(asiento(
                LineaNueva.debito(CodigoCuenta.CARTERA_POR_VENCER, "CAPITAL", new BigDecimal("10000.00")),
                LineaNueva.credito(CodigoCuenta.CUENTA_CLIENTE, "NETO", new BigDecimal("9950.00"))), "1799999901"))
                .isInstanceOf(AsientoInvalidoException.class)
                .hasMessageContaining("no cuadra");
        verify(asientoContableRepository, never()).save(any());
    }

    @Test
    void rechazaUnaLineaConDebitoYCreditoALaVez() {
        assertThatThrownBy(() -> asientoService.registrar(asiento(
                new LineaNueva(CodigoCuenta.CARTERA_POR_VENCER, "CAPITAL", BigDecimal.TEN, BigDecimal.TEN),
                LineaNueva.credito(CodigoCuenta.CUENTA_CLIENTE, "NETO", BigDecimal.TEN)), "1799999901"))
                .isInstanceOf(AsientoInvalidoException.class);
    }

    @Test
    void rechazaUnaCuentaQueNoExisteEnElPlan() {
        when(cuentaContableRepository.existsByCodigo("CUENTA_CLIENTE")).thenReturn(false);
        assertThatThrownBy(() -> asientoService.registrar(asiento(
                LineaNueva.debito(CodigoCuenta.CARTERA_POR_VENCER, "CAPITAL", BigDecimal.TEN),
                LineaNueva.credito(CodigoCuenta.CUENTA_CLIENTE, "NETO", BigDecimal.TEN)), "1799999901"))
                .isInstanceOf(AsientoInvalidoException.class)
                .hasMessageContaining("CUENTA_CLIENTE");
    }

    @Test
    void unaClaveRepetidaDevuelveElAsientoExistenteSinGuardarOtro() {
        AsientoContable existente = new AsientoContable(3);
        existente.setTipoAsiento(TipoAsiento.DEVENGO);
        when(asientoContableRepository.findByClaveIdempotencia("DEV-2026-10-31")).thenReturn(Optional.of(existente));
        LineaAsiento linea = new LineaAsiento();
        linea.setDebito(new BigDecimal("8.67"));
        linea.setCredito(BigDecimal.ZERO);
        when(lineaAsientoRepository.findByIdAsientoOrderByNumero(3)).thenReturn(List.of(linea));
        ResultadoAsiento resultado = asientoService.registrar(asiento(
                LineaNueva.debito(CodigoCuenta.INTERESES_POR_COBRAR, "INTERES", BigDecimal.ONE),
                LineaNueva.credito(CodigoCuenta.INGRESOS_INTERESES, "INTERES", BigDecimal.ONE)), "1799999901");
        assertThat(resultado.repetido()).isTrue();
        assertThat(resultado.idAsiento()).isEqualTo(3);
        verify(asientoContableRepository, never()).save(any());
    }

    private AsientoNuevo asiento(LineaNueva... lineas) {
        return new AsientoNuevo(FECHA, TipoAsiento.DEVENGO, null, 1, "DEV-2026-10-31", "Devengo", List.of(lineas));
    }
}
