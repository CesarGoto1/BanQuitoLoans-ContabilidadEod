package com.grupob.banquito.contabilidadeod.cierre.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.EjecutorEtapa;
import com.grupob.banquito.contabilidadeod.cierre.EstadoCierre;
import com.grupob.banquito.contabilidadeod.cierre.ResultadoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.contabilidadeod.fechanegocio.FechaNegocioService;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CierreDiaServiceImplTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 10, 31);
    private static final String ANALISTA = "1799999901";

    private final RegistroCierre registroCierre = mock(RegistroCierre.class);
    private final FechaNegocioService fechaNegocioService = mock(FechaNegocioService.class);
    private final CierreDiaRepository cierreDiaRepository = mock(CierreDiaRepository.class);
    private final EjecucionEtapaRepository ejecucionEtapaRepository = mock(EjecucionEtapaRepository.class);
    private final List<TipoEtapa> ejecutadas = new ArrayList<>();
    private CierreDia cierre;

    @BeforeEach
    void preparar() {
        cierre = new CierreDia(1);
        cierre.setFechaNegocio(FECHA);
        cierre.setEstadoCierre(EstadoCierre.EN_PROCESO);
        cierre.setIntentos(1);
        cierre.setIniciadoEn(OffsetDateTime.now());
        when(fechaNegocioService.obtenerFechaActual()).thenReturn(FECHA);
        when(registroCierre.iniciar(FECHA, ANALISTA)).thenReturn(cierre);
        when(registroCierre.iniciarEjecucion(eq(1), any(), eq(ANALISTA))).thenAnswer(invocacion -> {
            EjecucionEtapa ejecucion = new EjecucionEtapa();
            ejecucion.setEtapa(invocacion.getArgument(1));
            return ejecucion;
        });
        when(cierreDiaRepository.findByFechaNegocio(FECHA)).thenReturn(Optional.of(cierre));
        when(ejecucionEtapaRepository.findByIdCierreOrderByIdEjecucion(1)).thenReturn(List.of());
    }

    @Test
    void ejecutaLasSeisEtapasEnOrdenYAvanzaLaFecha() {
        servicio(TipoEtapa.values()).ejecutar(ANALISTA);
        assertThat(ejecutadas).containsExactly(TipoEtapa.RECAUDACION, TipoEtapa.DEVENGO, TipoEtapa.MORA,
                TipoEtapa.CLASIFICACION, TipoEtapa.PROVISIONES, TipoEtapa.FOTOGRAFIA);
        verify(registroCierre).completar(1, ANALISTA);
    }

    @Test
    void siUnaEtapaFallaSeDetieneYNoAvanzaLaFecha() {
        CierreDiaServiceImpl servicio = new CierreDiaServiceImpl(registroCierre, fechaNegocioService, cierreDiaRepository,
                ejecucionEtapaRepository, List.of(ejecutor(TipoEtapa.RECAUDACION), fallida(TipoEtapa.DEVENGO), ejecutor(TipoEtapa.MORA)));
        servicio.ejecutar(ANALISTA);
        assertThat(ejecutadas).containsExactly(TipoEtapa.RECAUDACION);
        verify(registroCierre).marcarFallida(eq(1), any(), contains("Gestión de Cartera no responde"), eq(ANALISTA));
        verify(registroCierre, never()).completar(any(), anyString());
    }

    @Test
    void unaEtapaSinEjecutorDejaElCierreFallido() {
        servicio(TipoEtapa.RECAUDACION, TipoEtapa.DEVENGO, TipoEtapa.MORA, TipoEtapa.CLASIFICACION, TipoEtapa.FOTOGRAFIA).ejecutar(ANALISTA);
        verify(registroCierre).marcarFallida(eq(1), any(), contains("PROVISIONES todavía no está implementada"), eq(ANALISTA));
        assertThat(ejecutadas).doesNotContain(TipoEtapa.FOTOGRAFIA);
    }

    @Test
    void alReintentarNoRepiteLasEtapasYaExitosas() {
        when(registroCierre.etapaExitosa(1, TipoEtapa.RECAUDACION)).thenReturn(true);
        when(registroCierre.etapaExitosa(1, TipoEtapa.DEVENGO)).thenReturn(true);
        servicio(TipoEtapa.values()).ejecutar(ANALISTA);
        assertThat(ejecutadas).containsExactly(TipoEtapa.MORA, TipoEtapa.CLASIFICACION, TipoEtapa.PROVISIONES, TipoEtapa.FOTOGRAFIA);
        verify(registroCierre).completar(1, ANALISTA);
    }

    private CierreDiaServiceImpl servicio(TipoEtapa... etapas) {
        return new CierreDiaServiceImpl(registroCierre, fechaNegocioService, cierreDiaRepository, ejecucionEtapaRepository,
                Arrays.stream(etapas).map(this::ejecutor).toList());
    }

    private EjecutorEtapa ejecutor(TipoEtapa etapa) {
        return new EjecutorEtapa() {
            @Override
            public TipoEtapa etapa() {
                return etapa;
            }

            @Override
            public ResultadoEtapa ejecutar(ContextoEtapa contexto) {
                ejecutadas.add(etapa);
                return new ResultadoEtapa("Prueba", "ok");
            }
        };
    }

    private EjecutorEtapa fallida(TipoEtapa etapa) {
        return new EjecutorEtapa() {
            @Override
            public TipoEtapa etapa() {
                return etapa;
            }

            @Override
            public ResultadoEtapa ejecutar(ContextoEtapa contexto) {
                throw new IllegalStateException("Gestión de Cartera no responde.");
            }
        };
    }
}
