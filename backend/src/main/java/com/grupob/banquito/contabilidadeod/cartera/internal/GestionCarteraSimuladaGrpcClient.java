package com.grupob.banquito.contabilidadeod.cartera.internal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "contabilidadeod.integracion.gestioncartera", havingValue = "simulada", matchIfMissing = true)
public class GestionCarteraSimuladaGrpcClient implements ConsultaGestionCartera {

    @Override
    public DevengoCartera ejecutarDevengo(LocalDate fecha, String usuario) {
        return new DevengoCartera(3, new BigDecimal("8.6690"), new BigDecimal("2.1673"), BigDecimal.ZERO);
    }

    @Override
    public List<CorteCartera> obtenerCorte(String usuario) {
        return List.of(new CorteCartera("POR_VENCER", 1, new BigDecimal("10000.00")),
                new CorteCartera("VENCIDA", 2, new BigDecimal("13333.33")),
                new CorteCartera("EN_LITIGIO", 1, new BigDecimal("5000.00")));
    }

    @Override
    public ResultadoFotografia registrarFotografia(LocalDate fecha, List<TramoFotografia> operaciones, String usuario) {
        return new ResultadoFotografia(operaciones.size(), false);
    }
}
