package com.grupob.banquito.contabilidadeod.cierre.internal;

import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CierreDiaService {

    RespuestaCierre ejecutar(String usuario);

    RespuestaCierre obtener(LocalDate fechaNegocio);

    Page<RespuestaCierre> listar(Pageable paginacion);
}
