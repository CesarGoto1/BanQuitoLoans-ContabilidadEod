package com.grupob.banquito.contabilidadeod.fechanegocio.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grupob.banquito.contabilidadeod.fechanegocio.FechaNegocioNoDisponibleException;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class FechaNegocioServiceImplTest {

    private final FechaNegocioRepository fechaNegocioRepository = mock(FechaNegocioRepository.class);
    private final FechaNegocioServiceImpl fechaNegocioService = new FechaNegocioServiceImpl(fechaNegocioRepository);

    @Test
    void avanzaUnDiaDespuesDelCierre() {
        when(fechaNegocioRepository.findBySingletonTrue()).thenReturn(Optional.of(registro(LocalDate.of(2026, 10, 31))));
        when(fechaNegocioRepository.save(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
        assertThat(fechaNegocioService.avanzar(LocalDate.of(2026, 10, 31), "1799999901")).isEqualTo(LocalDate.of(2026, 11, 1));
    }

    @Test
    void noAvanzaSiElDiaCerradoNoEsElVigente() {
        when(fechaNegocioRepository.findBySingletonTrue()).thenReturn(Optional.of(registro(LocalDate.of(2026, 11, 1))));
        assertThatThrownBy(() -> fechaNegocioService.avanzar(LocalDate.of(2026, 10, 31), "1799999901"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void sinFechaConfiguradaInformaQueNoEstaDisponible() {
        when(fechaNegocioRepository.findBySingletonTrue()).thenReturn(Optional.empty());
        assertThatThrownBy(fechaNegocioService::obtenerFechaActual).isInstanceOf(FechaNegocioNoDisponibleException.class);
    }

    private FechaNegocio registro(LocalDate fecha) {
        FechaNegocio registro = new FechaNegocio(1);
        registro.setSingleton(true);
        registro.setFecha(fecha);
        return registro;
    }
}
