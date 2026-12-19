package com.grupob.banquito.contabilidadeod.cierre.internal;

import com.grupob.banquito.contabilidadeod.cierre.EstadoCierre;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CierreDiaRepository extends JpaRepository<CierreDia, Integer> {

    Optional<CierreDia> findByFechaNegocio(LocalDate fechaNegocio);

    boolean existsByEstadoCierreAndFechaNegocioNot(EstadoCierre estadoCierre, LocalDate fechaNegocio);
}
