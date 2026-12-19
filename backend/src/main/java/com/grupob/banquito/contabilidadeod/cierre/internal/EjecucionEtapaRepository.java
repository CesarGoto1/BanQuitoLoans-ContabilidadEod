package com.grupob.banquito.contabilidadeod.cierre.internal;

import com.grupob.banquito.contabilidadeod.cierre.EstadoEjecucion;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EjecucionEtapaRepository extends JpaRepository<EjecucionEtapa, Integer> {

    List<EjecucionEtapa> findByIdCierreOrderByIdEjecucion(Integer idCierre);

    boolean existsByIdCierreAndEtapaAndEstado(Integer idCierre, TipoEtapa etapa, EstadoEjecucion estado);

    long countByIdCierreAndEtapa(Integer idCierre, TipoEtapa etapa);
}
