package com.grupob.banquito.contabilidadeod.fechanegocio;

import java.time.LocalDate;

public interface FechaNegocioService {

    LocalDate obtenerFechaActual();

    LocalDate avanzar(LocalDate fechaCerrada, String usuario);
}
