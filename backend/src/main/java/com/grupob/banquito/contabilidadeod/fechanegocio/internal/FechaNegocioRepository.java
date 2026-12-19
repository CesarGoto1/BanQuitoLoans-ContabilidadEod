package com.grupob.banquito.contabilidadeod.fechanegocio.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FechaNegocioRepository extends JpaRepository<FechaNegocio, Integer> {

    Optional<FechaNegocio> findBySingletonTrue();
}
