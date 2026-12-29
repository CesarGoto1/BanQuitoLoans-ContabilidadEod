package com.grupob.banquito.contabilidadeod.provision;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public interface ConsultaProvisiones {

    Map<Integer, BigDecimal> provisionesPorOperacion(LocalDate fechaNegocio);
}
