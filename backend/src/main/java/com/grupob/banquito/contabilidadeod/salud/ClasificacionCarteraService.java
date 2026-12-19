package com.grupob.banquito.contabilidadeod.salud;

import java.time.LocalDate;
import java.util.List;

public interface ClasificacionCarteraService {

    List<OperacionClasificada> listar(LocalDate fecha, String usuario);
}
