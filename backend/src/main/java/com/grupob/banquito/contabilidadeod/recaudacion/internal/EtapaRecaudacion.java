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
        if (resultado.nombreArchivo().isBlank()) {
            return new ResultadoEtapa("RecaudacionCobro", "Sin archivo de recaudación para la fecha " + contexto.fecha() + ".");
        }
        return new ResultadoEtapa("RecaudacionCobro", "Archivo " + resultado.nombreArchivo() + " (" + resultado.estado()
                + (resultado.codigoError().isBlank() ? "" : ", " + resultado.codigoError()) + "); aceptados: " + resultado.aceptados()
                + "; rechazados: " + resultado.rechazados() + "; duplicados: " + resultado.duplicados()
                + "; monto del archivo USD " + resultado.montoTotal().toPlainString() + ".");
    }
}
