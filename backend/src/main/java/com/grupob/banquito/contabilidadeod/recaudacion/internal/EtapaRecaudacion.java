package com.grupob.banquito.contabilidadeod.recaudacion.internal;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.EjecutorEtapa;
import com.grupob.banquito.contabilidadeod.cierre.ResultadoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import org.springframework.stereotype.Component;

@Component
public class EtapaRecaudacion implements EjecutorEtapa {

    private final ConsultaRecaudacionCobro consultaRecaudacionCobro;

    public EtapaRecaudacion(ConsultaRecaudacionCobro consultaRecaudacionCobro) {
        this.consultaRecaudacionCobro = consultaRecaudacionCobro;
    }

    @Override
    public TipoEtapa etapa() {
        return TipoEtapa.RECAUDACION;
    }

    @Override
    public ResultadoEtapa ejecutar(ContextoEtapa contexto) {
        ResultadoRecaudacion resultado = consultaRecaudacionCobro.ejecutarRecaudacion(contexto.fecha(), contexto.usuario());
        if (resultado.archivosProcesados() == 0) {
            return new ResultadoEtapa("RecaudacionCobro", "Sin archivos de recaudación para la fecha " + contexto.fecha() + ".");
        }
        return new ResultadoEtapa("RecaudacionCobro", "Archivos: " + resultado.archivosProcesados()
                + "; registros: " + resultado.registrosProcesados() + "; pagos aplicados: " + resultado.pagosAplicados()
                + "; monto aplicado USD " + resultado.montoAplicado().toPlainString()
                + "; monto rechazado USD " + resultado.montoRechazado().toPlainString() + ".");
    }
}
