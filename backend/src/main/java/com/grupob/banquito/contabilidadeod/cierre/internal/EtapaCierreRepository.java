package com.grupob.banquito.contabilidadeod.cierre.internal;

import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EtapaCierreRepository extends JpaRepository<EtapaCierre, Integer> {

    Optional<EtapaCierre> findByIdCierreAndEtapa(Integer idCierre, TipoEtapa etapa);
}
