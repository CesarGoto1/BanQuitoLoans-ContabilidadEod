package com.grupob.banquito.contabilidadeod.salud.internal;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.EjecutorEtapa;
import com.grupob.banquito.contabilidadeod.cierre.ResultadoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import com.grupob.banquito.contabilidadeod.contabilidad.MovimientoContableService;
import org.springframework.stereotype.Component;

@Component
public class EtapaClasificacion implements EjecutorEtapa {

    private final ConsultaSaludCrediticia consultaSaludCrediticia;
    private final MovimientoContableService movimientoContableService;

    public EtapaClasificacion(ConsultaSaludCrediticia consultaSaludCrediticia, MovimientoContableService movimientoContableService) {
        this.consultaSaludCrediticia = consultaSaludCrediticia;
        this.movimientoContableService = movimientoContableService;
    }

    @Override
    public TipoEtapa etapa() {
        return TipoEtapa.CLASIFICACION;
    }

    @Override
    public ResultadoEtapa ejecutar(ContextoEtapa contexto) {
        ResultadoEtapaSalud resultado = consultaSaludCrediticia.ejecutarEtapa(TipoEtapa.CLASIFICACION, contexto.fecha(), contexto.usuario());
        int asientos = 0;
        int castigos = 0;
        for (CambioClasificacion cambio : resultado.cambios()) {
            asientos += movimientoContableService.registrarCambioEstado(contexto.fecha(), contexto.idCierre(), cambio.idOperacion(),
                    cambio.estadoAnterior(), cambio.estadoNuevo(), cambio.saldoCapital(), contexto.usuario()).size();
            if (cambio.estadoNuevo() == EstadoCartera.CASTIGADA) {
                castigos++;
            }
        }
        return new ResultadoEtapa("SaludCrediticia", "Operaciones clasificadas: " + resultado.operacionesProcesadas()
                + "; cambios de estado: " + resultado.cambios().size() + "; castigos: " + castigos
                + "; asientos registrados: " + asientos + ".");
    }
}
