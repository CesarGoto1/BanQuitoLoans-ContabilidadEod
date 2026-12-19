package com.grupob.banquito.contabilidadeod.contabilidad.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CuentaContableRepository extends JpaRepository<CuentaContable, Integer> {

    Optional<CuentaContable> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);
}
