package com.grupob.banquito.contabilidadeod.provision.internal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProvisionCarteraRepository extends JpaRepository<ProvisionCartera, Integer> {

    Optional<ProvisionCartera> findByIdOperacionAndFechaNegocio(Integer idOperacion, LocalDate fechaNegocio);

    Optional<ProvisionCartera> findFirstByIdOperacionAndFechaNegocioLessThanOrderByFechaNegocioDesc(Integer idOperacion, LocalDate fechaNegocio);

    Page<ProvisionCartera> findByFechaNegocio(LocalDate fechaNegocio, Pageable paginacion);

    @Query("select coalesce(sum(p.provision), 0) from ProvisionCartera p where p.fechaNegocio = :fechaNegocio")
    BigDecimal sumarProvision(LocalDate fechaNegocio);

    @Query("select coalesce(sum(p.variacion), 0) from ProvisionCartera p where p.fechaNegocio = :fechaNegocio")
    BigDecimal sumarVariacion(LocalDate fechaNegocio);
}
