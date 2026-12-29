package com.grupob.banquito.contabilidadeod.salud.internal;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.EjecutorEtapa;
import com.grupob.banquito.contabilidadeod.cierre.ResultadoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.contabilidadeod.contabilidad.MovimientoContableService;
import org.springframework.stereotype.Component;

@Component
public class EtapaMora implements EjecutorEtapa {

    private final ConsultaSaludCrediticia consultaSaludCrediticia;
    private final MovimientoContableService movimientoContableService;

    public EtapaMora(ConsultaSaludCrediticia consultaSaludCrediticia, MovimientoContableService movimientoContableService) {
        this.consultaSaludCrediticia = consultaSaludCrediticia;
        this.movimientoContableService = movimientoContableService;
    }

    @Override
    public TipoEtapa etapa() {
        return TipoEtapa.MORA;
    }

    @Override
    public ResultadoEtapa ejecutar(ContextoEtapa contexto) {
        ResultadoEtapaSalud resultado = consultaSaludCrediticia.ejecutarEtapa(TipoEtapa.MORA, contexto.fecha(), contexto.usuario());
        int asientos = movimientoContableService.registrarMora(contexto.fecha(), contexto.idCierre(),
                resultado.moraReconocida(), resultado.moraCuentasOrden(), contexto.usuario()).size();
        for (CambioClasificacion cambio : resultado.cambios()) {
            asientos += movimientoContableService.registrarCambioEstado(contexto.fecha(), contexto.idCierre(), cambio.idOperacion(),
                    cambio.estadoAnterior(), cambio.estadoNuevo(), cambio.saldoCapital(), contexto.usuario()).size();
        }
        return new ResultadoEtapa("SaludCrediticia", "Operaciones con mora: " + resultado.operacionesProcesadas()
                + "; mora reconocida USD " + resultado.moraReconocida().toPlainString()
                + "; mora en cuentas de orden USD " + resultado.moraCuentasOrden().toPlainString()
                + "; operaciones que pasan a vencida: " + resultado.cambios().size()
                + "; asientos registrados: " + asientos + ".");
    }
}
