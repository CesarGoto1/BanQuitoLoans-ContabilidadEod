package com.grupob.banquito.contabilidadeod.salud.internal;

import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.contabilidadeod.salud.OperacionClasificada;
import java.time.LocalDate;
import java.util.List;

public interface ConsultaSaludCrediticia {

    ResultadoEtapaSalud ejecutarEtapa(TipoEtapa etapa, LocalDate fecha, String usuario);

    List<OperacionClasificada> listarClasificacion(LocalDate fecha, String usuario);
}
