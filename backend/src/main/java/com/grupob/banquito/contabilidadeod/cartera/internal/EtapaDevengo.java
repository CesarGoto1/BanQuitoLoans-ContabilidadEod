package com.grupob.banquito.contabilidadeod.cartera.internal;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.EjecutorEtapa;
import com.grupob.banquito.contabilidadeod.cierre.ResultadoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.contabilidadeod.contabilidad.MovimientoContableService;
import com.grupob.banquito.contabilidadeod.contabilidad.ResultadoAsiento;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class EtapaDevengo implements EjecutorEtapa {

    private final ConsultaGestionCartera consultaGestionCartera;
    private final MovimientoContableService movimientoContableService;

    public EtapaDevengo(ConsultaGestionCartera consultaGestionCartera, MovimientoContableService movimientoContableService) {
        this.consultaGestionCartera = consultaGestionCartera;
        this.movimientoContableService = movimientoContableService;
    }

    @Override
    public TipoEtapa etapa() {
        return TipoEtapa.DEVENGO;
    }

    @Override
    public ResultadoEtapa ejecutar(ContextoEtapa contexto) {
        DevengoCartera devengo = consultaGestionCartera.ejecutarDevengo(contexto.fecha(), contexto.usuario());
        List<ResultadoAsiento> asientos = movimientoContableService.registrarDevengo(contexto.fecha(), contexto.idCierre(),
                devengo.interesReconocido(), devengo.interesCuentasOrden(), devengo.ajustesDevengo(), contexto.usuario());
        return new ResultadoEtapa("GestionCartera", "Operaciones devengadas: " + devengo.operacionesProcesadas()
                + "; interés reconocido USD " + devengo.interesReconocido().toPlainString()
                + "; interés en cuentas de orden USD " + devengo.interesCuentasOrden().toPlainString()
                + "; ajustes de devengo USD " + devengo.ajustesDevengo().toPlainString()
                + "; asientos registrados: " + asientos.size() + ".");
    }
}
