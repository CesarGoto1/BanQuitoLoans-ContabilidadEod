package com.grupob.banquito.contabilidadeod.contabilidad.internal;

import com.grupob.banquito.contabilidadeod.contabilidad.TipoAsiento;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AsientoContableRepository extends JpaRepository<AsientoContable, Integer> {

    Optional<AsientoContable> findByClaveIdempotencia(String claveIdempotencia);

    Page<AsientoContable> findByFechaAsiento(LocalDate fechaAsiento, Pageable paginacion);

    Page<AsientoContable> findByFechaAsientoAndTipoAsiento(LocalDate fechaAsiento, TipoAsiento tipoAsiento, Pageable paginacion);
}
