package com.grupob.banquito.contabilidadeod.contabilidad;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface AsientoService {

    ResultadoAsiento registrar(AsientoNuevo asiento, String usuario);

    CuadreDia obtenerCuadre(LocalDate fecha);

    BigDecimal obtenerSaldo(CodigoCuenta cuenta, LocalDate hasta);
}
