package com.grupob.banquito.contabilidadeod.cartera.internal;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.EjecutorEtapa;
import com.grupob.banquito.contabilidadeod.cierre.ResultadoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.contabilidadeod.contabilidad.AsientoService;
import com.grupob.banquito.contabilidadeod.contabilidad.CodigoCuenta;
import com.grupob.banquito.contabilidadeod.contabilidad.CuadreDia;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class EtapaFotografia implements EjecutorEtapa {

    private final ConsultaGestionCartera consultaGestionCartera;
    private final AsientoService asientoService;

    public EtapaFotografia(ConsultaGestionCartera consultaGestionCartera, AsientoService asientoService) {
        this.consultaGestionCartera = consultaGestionCartera;
        this.asientoService = asientoService;
    }

    @Override
    public TipoEtapa etapa() {
        return TipoEtapa.FOTOGRAFIA;
    }

    @Override
    public ResultadoEtapa ejecutar(ContextoEtapa contexto) {
        CuadreDia cuadre = asientoService.obtenerCuadre(contexto.fecha());
        if (!cuadre.cuadrado()) {
            throw new IllegalStateException("La contabilidad del día no cuadra: débitos USD " + cuadre.totalDebito().toPlainString()
                    + " y créditos USD " + cuadre.totalCredito().toPlainString() + ".");
        }
        List<CorteCartera> corte = consultaGestionCartera.obtenerCorte(contexto.usuario());
        BigDecimal provisiones = asientoService.obtenerSaldo(CodigoCuenta.PROVISIONES_CARTERA, contexto.fecha()).negate();
        String cartera = corte.stream()
                .map(fila -> fila.estadoCartera() + " " + fila.operaciones() + " op. USD " + fila.saldoCapital().toPlainString())
                .collect(Collectors.joining(", "));
        return new ResultadoEtapa("ContabilidadEod", "Cartera: " + (cartera.isEmpty() ? "sin operaciones" : cartera)
                + "; débitos = créditos = USD " + cuadre.totalDebito().toPlainString()
                + "; provisiones constituidas USD " + provisiones.toPlainString() + ".");
    }
}
