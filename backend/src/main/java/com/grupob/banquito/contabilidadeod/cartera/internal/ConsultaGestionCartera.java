package com.grupob.banquito.contabilidadeod.cartera.internal;

import java.time.LocalDate;
import java.util.List;

public interface ConsultaGestionCartera {

    DevengoCartera ejecutarDevengo(LocalDate fecha, String usuario);

    List<CorteCartera> obtenerCorte(String usuario);

    ResultadoFotografia registrarFotografia(LocalDate fecha, List<TramoFotografia> operaciones, String usuario);
}
