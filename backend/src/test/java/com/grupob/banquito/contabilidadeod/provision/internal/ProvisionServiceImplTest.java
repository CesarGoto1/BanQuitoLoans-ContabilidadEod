package com.grupob.banquito.contabilidadeod.provision.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import com.grupob.banquito.contabilidadeod.contabilidad.AsientoNuevo;
import com.grupob.banquito.contabilidadeod.contabilidad.AsientoService;
import com.grupob.banquito.contabilidadeod.contabilidad.CodigoCuenta;
import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import com.grupob.banquito.contabilidadeod.contabilidad.LineaNueva;
import com.grupob.banquito.contabilidadeod.contabilidad.ResultadoAsiento;
import com.grupob.banquito.contabilidadeod.contabilidad.TipoAsiento;
import com.grupob.banquito.contabilidadeod.salud.ClasificacionCarteraService;
import com.grupob.banquito.contabilidadeod.salud.OperacionClasificada;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

class ProvisionServiceImplTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 10, 31);
    private static final String USUARIO = "sistema";
    private static final ContextoEtapa CONTEXTO = new ContextoEtapa(7, FECHA, USUARIO);

    private final ClasificacionCarteraService clasificacionCarteraService = mock(ClasificacionCarteraService.class);
    private final ProvisionCarteraRepository provisionCarteraRepository = mock(ProvisionCarteraRepository.class);
    private final AsientoService asientoService = mock(AsientoService.class);
    private final ProvisionServiceImpl provisionService = new ProvisionServiceImpl(clasificacionCarteraService,
            provisionCarteraRepository, asientoService);

    @BeforeEach
    void preparar() {
        when(provisionCarteraRepository.findFirstByIdOperacionAndFechaNegocioLessThanOrderByFechaNegocioDesc(any(), eq(FECHA)))
                .thenReturn(Optional.empty());
        when(provisionCarteraRepository.findByIdOperacionAndFechaNegocio(any(), eq(FECHA))).thenReturn(Optional.empty());
        when(provisionCarteraRepository.findByFechaNegocio(eq(FECHA.minusDays(1)), any())).thenReturn(Page.empty());
        when(asientoService.registrar(any(), anyString())).thenReturn(
                new ResultadoAsiento(50, TipoAsiento.PROVISION, BigDecimal.ONE, BigDecimal.ONE, false));
    }

    @Test
    void primerDiaProvisionaTodaLaCartera() {
        when(clasificacionCarteraService.listar(FECHA, USUARIO)).thenReturn(List.of(
                clasificada(1, EstadoCartera.POR_VENCER, "10000.00", "0.0100"),
                clasificada(2, EstadoCartera.VENCIDA, "10000.00", "0.0500"),
                clasificada(3, EstadoCartera.EN_LITIGIO, "5000.00", "0.6000"),
                clasificada(4, EstadoCartera.VENCIDA, "3333.33", "0.2500")));
        ResultadoProvision resultado = provisionService.calcular(CONTEXTO);
        assertThat(resultado.operacionesProvisionadas()).isEqualTo(4);
        assertThat(resultado.provisionTotal()).isEqualByComparingTo("4433.33");
        assertThat(resultado.variacionTotal()).isEqualByComparingTo("4433.33");
        assertThat(resultado.idAsiento()).isEqualTo(50);
        AsientoNuevo asiento = asientoRegistrado();
        assertThat(asiento.tipoAsiento()).isEqualTo(TipoAsiento.PROVISION);
        assertThat(asiento.claveIdempotencia()).isEqualTo("PRO-2026-10-31");
        assertThat(asiento.idCierre()).isEqualTo(7);
        assertThat(asiento.lineas()).containsExactly(
                LineaNueva.debito(CodigoCuenta.GASTO_PROVISIONES, "PROVISION", new BigDecimal("4433.33")),
                LineaNueva.credito(CodigoCuenta.PROVISIONES_CARTERA, "PROVISION", new BigDecimal("4433.33")));
    }

    @Test
    void registraSoloLaVariacionFrenteAlDiaAnterior() {
        when(clasificacionCarteraService.listar(FECHA, USUARIO)).thenReturn(List.of(
                clasificada(2, EstadoCartera.VENCIDA, "10000.00", "0.0500")));
        anteriorDe(2, "10000.00", "0.0100", "100.00");
        ResultadoProvision resultado = provisionService.calcular(CONTEXTO);
        assertThat(resultado.provisionTotal()).isEqualByComparingTo("500.00");
        assertThat(resultado.variacionTotal()).isEqualByComparingTo("400.00");
        assertThat(filaGuardada().getVariacion()).isEqualByComparingTo("400.00");
    }

    @Test
    void variacionNegativaInvierteElAsiento() {
        when(clasificacionCarteraService.listar(FECHA, USUARIO)).thenReturn(List.of(
                clasificada(2, EstadoCartera.POR_VENCER, "10000.00", "0.0100")));
        anteriorDe(2, "10000.00", "0.0500", "500.00");
        ResultadoProvision resultado = provisionService.calcular(CONTEXTO);
        assertThat(resultado.variacionTotal()).isEqualByComparingTo("-400.00");
        assertThat(asientoRegistrado().lineas()).containsExactly(
                LineaNueva.debito(CodigoCuenta.PROVISIONES_CARTERA, "PROVISION", new BigDecimal("400.00")),
                LineaNueva.credito(CodigoCuenta.GASTO_PROVISIONES, "PROVISION", new BigDecimal("400.00")));
    }

    @Test
    void castigadaCompletaAlCienPorCiento() {
        when(clasificacionCarteraService.listar(FECHA, USUARIO)).thenReturn(List.of(
                clasificada(3, EstadoCartera.CASTIGADA, "5000.00", "1.0000")));
        anteriorDe(3, "5000.00", "0.6000", "3000.00");
        ResultadoProvision resultado = provisionService.calcular(CONTEXTO);
        assertThat(resultado.provisionTotal()).isEqualByComparingTo("5000.00");
        assertThat(resultado.variacionTotal()).isEqualByComparingTo("2000.00");
    }

    @Test
    void castigadaConRecuperacionNoReversaLaProvision() {
        when(clasificacionCarteraService.listar(FECHA, USUARIO)).thenReturn(List.of(
                clasificada(3, EstadoCartera.CASTIGADA, "4000.00", "1.0000")));
        anteriorDe(3, "5000.00", "1.0000", "5000.00");
        ResultadoProvision resultado = provisionService.calcular(CONTEXTO);
        assertThat(resultado.variacionTotal()).isEqualByComparingTo("0.00");
        verify(asientoService, never()).registrar(any(), anyString());
    }

    @Test
    void liberaLaProvisionDeUnaOperacionCancelada() {
        when(clasificacionCarteraService.listar(FECHA, USUARIO)).thenReturn(List.of());
        ProvisionCartera previa = provision(1, "10000.00", "0.0100", "100.00");
        when(provisionCarteraRepository.findByFechaNegocio(eq(FECHA.minusDays(1)), any())).thenReturn(new PageImpl<>(List.of(previa)));
        ResultadoProvision resultado = provisionService.calcular(CONTEXTO);
        ProvisionCartera fila = filaGuardada();
        assertThat(fila.getProvision()).isEqualByComparingTo("0.00");
        assertThat(fila.getVariacion()).isEqualByComparingTo("-100.00");
        assertThat(resultado.variacionTotal()).isEqualByComparingTo("-100.00");
        assertThat(asientoRegistrado().lineas().get(0).cuenta()).isEqualTo(CodigoCuenta.PROVISIONES_CARTERA);
    }

    @Test
    void sinVariacionNoRegistraAsiento() {
        when(clasificacionCarteraService.listar(FECHA, USUARIO)).thenReturn(List.of(
                clasificada(1, EstadoCartera.POR_VENCER, "10000.00", "0.0100")));
        anteriorDe(1, "10000.00", "0.0100", "100.00");
        ResultadoProvision resultado = provisionService.calcular(CONTEXTO);
        assertThat(resultado.variacionTotal()).isEqualByComparingTo("0.00");
        assertThat(resultado.idAsiento()).isNull();
        verify(asientoService, never()).registrar(any(), anyString());
    }

    @Test
    void reintentoActualizaLaFilaExistente() {
        when(clasificacionCarteraService.listar(FECHA, USUARIO)).thenReturn(List.of(
                clasificada(1, EstadoCartera.POR_VENCER, "10000.00", "0.0100")));
        ProvisionCartera existente = provision(1, "10000.00", "0.0100", "100.00");
        existente.setIdProvisionCartera(99);
        when(provisionCarteraRepository.findByIdOperacionAndFechaNegocio(1, FECHA)).thenReturn(Optional.of(existente));
        provisionService.calcular(CONTEXTO);
        ProvisionCartera fila = filaGuardada();
        assertThat(fila.getIdProvisionCartera()).isEqualTo(99);
        assertThat(fila.getUsuarioModificacion()).isEqualTo(USUARIO);
        assertThat(fila.getFechaModificacion()).isNotNull();
    }

    private void anteriorDe(Integer idOperacion, String saldo, String porcentaje, String valor) {
        when(provisionCarteraRepository.findFirstByIdOperacionAndFechaNegocioLessThanOrderByFechaNegocioDesc(idOperacion, FECHA))
                .thenReturn(Optional.of(provision(idOperacion, saldo, porcentaje, valor)));
    }

    private AsientoNuevo asientoRegistrado() {
        ArgumentCaptor<AsientoNuevo> captor = ArgumentCaptor.forClass(AsientoNuevo.class);
        verify(asientoService).registrar(captor.capture(), eq(USUARIO));
        return captor.getValue();
    }

    private ProvisionCartera filaGuardada() {
        ArgumentCaptor<ProvisionCartera> captor = ArgumentCaptor.forClass(ProvisionCartera.class);
        verify(provisionCarteraRepository).save(captor.capture());
        return captor.getValue();
    }

    private static OperacionClasificada clasificada(Integer idOperacion, EstadoCartera estado, String saldo, String porcentaje) {
        return new OperacionClasificada(idOperacion, "OP-2026-00000" + idOperacion, estado, "TRAMO", 0, new BigDecimal(saldo),
                new BigDecimal(porcentaje));
    }

    private static ProvisionCartera provision(Integer idOperacion, String saldo, String porcentaje, String valor) {
        ProvisionCartera provision = new ProvisionCartera();
        provision.setIdOperacion(idOperacion);
        provision.setFechaNegocio(FECHA.minusDays(1));
        provision.setSaldoBase(new BigDecimal(saldo));
        provision.setPorcentaje(new BigDecimal(porcentaje));
        provision.setProvision(new BigDecimal(valor));
        provision.setVariacion(BigDecimal.ZERO);
        return provision;
    }
}
