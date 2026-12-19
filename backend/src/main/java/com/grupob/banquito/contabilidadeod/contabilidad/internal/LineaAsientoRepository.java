package com.grupob.banquito.contabilidadeod.contabilidad.internal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LineaAsientoRepository extends JpaRepository<LineaAsiento, Integer> {

    List<LineaAsiento> findByIdAsientoOrderByNumero(Integer idAsiento);

    @Query("select new com.grupob.banquito.contabilidadeod.contabilidad.internal.TotalCuenta(l.cuentaCodigo, sum(l.debito), sum(l.credito)) "
            + "from LineaAsiento l, AsientoContable a where l.idAsiento = a.idAsiento and a.fechaAsiento = :fecha "
            + "group by l.cuentaCodigo order by l.cuentaCodigo")
    List<TotalCuenta> totalizarPorCuenta(LocalDate fecha);

    @Query("select coalesce(sum(l.debito), 0) - coalesce(sum(l.credito), 0) "
            + "from LineaAsiento l, AsientoContable a where l.idAsiento = a.idAsiento "
            + "and l.cuentaCodigo = :cuentaCodigo and a.fechaAsiento <= :hasta")
    BigDecimal calcularSaldo(String cuentaCodigo, LocalDate hasta);
}
