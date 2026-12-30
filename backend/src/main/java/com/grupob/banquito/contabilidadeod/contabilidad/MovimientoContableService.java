package com.grupob.banquito.contabilidadeod.contabilidad;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface MovimientoContableService {

    ResultadoAsiento registrarDesembolso(DesembolsoContable desembolso, String usuario);

    ResultadoAsiento registrarPago(PagoContable pago, String usuario);

    ResultadoAsiento registrarSolucionSalud(SolucionSaludContable solucion, String usuario);

    List<ResultadoAsiento> registrarDevengo(LocalDate fecha, Integer idCierre, BigDecimal interesReconocido,
            BigDecimal interesCuentasOrden, BigDecimal ajustesDevengo, String usuario);

    List<ResultadoAsiento> registrarMora(LocalDate fecha, Integer idCierre, BigDecimal moraReconocida,
            BigDecimal moraCuentasOrden, String usuario);

    List<ResultadoAsiento> registrarCambioEstado(LocalDate fecha, Integer idCierre, Integer idOperacion,
            EstadoCartera estadoAnterior, EstadoCartera estadoNuevo, BigDecimal saldoCapital, String usuario);
}
