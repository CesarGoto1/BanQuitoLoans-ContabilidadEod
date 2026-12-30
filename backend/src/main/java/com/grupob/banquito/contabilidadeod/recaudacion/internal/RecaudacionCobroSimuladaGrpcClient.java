package com.grupob.banquito.contabilidadeod.recaudacion.internal;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "contabilidadeod.integracion.recaudacioncobro", havingValue = "simulada", matchIfMissing = true)
public class RecaudacionCobroSimuladaGrpcClient implements ConsultaRecaudacionCobro {

    @Override
    public ResultadoRecaudacion ejecutarRecaudacion(LocalDate fecha, String usuario) {
        return new ResultadoRecaudacion("", "SIN_ARCHIVO", "", 0, 0, 0, BigDecimal.ZERO);
    }
}
