package com.grupob.banquito.contabilidadeod.provision.internal;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.EjecutorEtapa;
import com.grupob.banquito.contabilidadeod.cierre.ResultadoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import org.springframework.stereotype.Component;

@Component
public class EtapaProvisiones implements EjecutorEtapa {

    private final ProvisionService provisionService;

    public EtapaProvisiones(ProvisionService provisionService) {
        this.provisionService = provisionService;
    }

    @Override
    public TipoEtapa etapa() {
        return TipoEtapa.PROVISIONES;
    }

    @Override
    public ResultadoEtapa ejecutar(ContextoEtapa contexto) {
        ResultadoProvision resultado = provisionService.calcular(contexto);
        return new ResultadoEtapa("ContabilidadEod", "Operaciones provisionadas: " + resultado.operacionesProvisionadas()
                + "; provisión total USD " + resultado.provisionTotal().toPlainString()
                + "; variación del día USD " + resultado.variacionTotal().toPlainString()
                + "; asientos registrados: " + (resultado.idAsiento() == null ? 0 : 1) + ".");
    }
}
