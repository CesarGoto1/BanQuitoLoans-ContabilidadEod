package com.grupob.banquito.contabilidadeod.provision.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.ResultadoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class EtapaProvisionesTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 10, 31);

    private final ProvisionService provisionService = mock(ProvisionService.class);
    private final EtapaProvisiones etapa = new EtapaProvisiones(provisionService);

    @Test
    void ejecutaLaEtapaDeProvisionesDelCierre() {
        ContextoEtapa contexto = new ContextoEtapa(7, FECHA, "sistema");
        when(provisionService.calcular(contexto)).thenReturn(new ResultadoProvision(FECHA, 4, new BigDecimal("4433.33"),
                new BigDecimal("4433.33"), 50));
        ResultadoEtapa resultado = etapa.ejecutar(contexto);
        assertThat(etapa.etapa()).isEqualTo(TipoEtapa.PROVISIONES);
        assertThat(resultado.servicio()).isEqualTo("ContabilidadEod");
        assertThat(resultado.resumen()).contains("Operaciones provisionadas: 4").contains("provisión total USD 4433.33")
                .contains("asientos registrados: 1");
    }
}
