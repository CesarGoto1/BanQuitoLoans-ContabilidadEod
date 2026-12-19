package com.grupob.banquito.contabilidadeod.recaudacion.internal;

import java.time.LocalDate;

public interface ConsultaRecaudacionCobro {

    ResultadoRecaudacion ejecutarRecaudacion(LocalDate fecha, String usuario);
}
