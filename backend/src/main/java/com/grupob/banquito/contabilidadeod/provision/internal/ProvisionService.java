package com.grupob.banquito.contabilidadeod.provision.internal;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProvisionService {

    ResultadoProvision calcular(ContextoEtapa contexto);

    Page<RespuestaProvision> listar(LocalDate fechaNegocio, Pageable paginacion);
}
