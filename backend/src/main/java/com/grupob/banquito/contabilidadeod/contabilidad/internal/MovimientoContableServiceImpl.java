package com.grupob.banquito.contabilidadeod.contabilidad.internal;

import com.grupob.banquito.contabilidadeod.contabilidad.AsientoInvalidoException;
import com.grupob.banquito.contabilidadeod.contabilidad.AsientoNuevo;
import com.grupob.banquito.contabilidadeod.contabilidad.AsientoService;
import com.grupob.banquito.contabilidadeod.contabilidad.CodigoCuenta;
import com.grupob.banquito.contabilidadeod.contabilidad.DesembolsoContable;
import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import com.grupob.banquito.contabilidadeod.contabilidad.LineaNueva;
import com.grupob.banquito.contabilidadeod.contabilidad.MovimientoContableService;
import com.grupob.banquito.contabilidadeod.contabilidad.PagoContable;
import com.grupob.banquito.contabilidadeod.contabilidad.ResultadoAsiento;
import com.grupob.banquito.contabilidadeod.contabilidad.SolucionSaludContable;
import com.grupob.banquito.contabilidadeod.contabilidad.TipoAsiento;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MovimientoContableServiceImpl implements MovimientoContableService {

    private final AsientoService asientoService;

    public MovimientoContableServiceImpl(AsientoService asientoService) {
        this.asientoService = asientoService;
    }

    @Override
    @Transactional
    public ResultadoAsiento registrarDesembolso(DesembolsoContable desembolso, String usuario) {
        if (desembolso.montoAprobado().compareTo(desembolso.montoNeto().add(desembolso.contribucionSolca())) != 0) {
            throw new AsientoInvalidoException("El monto aprobado debe ser igual al monto neto más la contribución SOLCA.");
        }
        return asientoService.registrar(new AsientoNuevo(desembolso.fecha(), TipoAsiento.DESEMBOLSO, desembolso.idOperacion(), null,
                "DES-" + desembolso.numeroOperacion(), "Desembolso de la operación " + desembolso.numeroOperacion(),
                List.of(LineaNueva.debito(CodigoCuenta.CARTERA_POR_VENCER, "CAPITAL", desembolso.montoAprobado()),
                        LineaNueva.credito(CodigoCuenta.CUENTA_CLIENTE, "NETO", desembolso.montoNeto()),
                        LineaNueva.credito(CodigoCuenta.SOLCA_POR_PAGAR, "SOLCA", desembolso.contribucionSolca()))), usuario);
    }

    @Override
    @Transactional
    public ResultadoAsiento registrarPago(PagoContable pago, String usuario) {
        BigDecimal capital = valor(pago.capital());
        BigDecimal interes = valor(pago.interes());
        BigDecimal mora = valor(pago.mora());
        BigDecimal seguro = valor(pago.seguro());
        BigDecimal total = capital.add(interes).add(mora).add(seguro);
        if (total.signum() <= 0) {
            throw new AsientoInvalidoException("El pago debe tener un valor aplicado mayor a cero.");
        }
        boolean recuperacion = pago.esRecuperacion() || pago.estadoCartera() == EstadoCartera.CASTIGADA;
        List<LineaNueva> lineas = new ArrayList<>();
        lineas.add(LineaNueva.debito(CodigoCuenta.RECAUDACIONES_POR_APLICAR, "PAGO", total));
        if (recuperacion) {
            lineas.add(LineaNueva.credito(CodigoCuenta.INGRESOS_RECUPERACIONES, "RECUPERACION", capital.add(interes).add(mora)));
        } else {
            lineas.add(LineaNueva.credito(pago.estadoCartera().getCuentaCartera(), "CAPITAL", capital));
            lineas.add(LineaNueva.credito(CodigoCuenta.INTERESES_POR_COBRAR, "INTERES", interes));
            lineas.add(LineaNueva.credito(CodigoCuenta.INTERESES_MORA_POR_COBRAR, "MORA", mora));
        }
        lineas.add(LineaNueva.credito(CodigoCuenta.SEGUROS_POR_PAGAR, "SEGURO", seguro));
        return asientoService.registrar(new AsientoNuevo(pago.fecha(), recuperacion ? TipoAsiento.RECUPERACION : TipoAsiento.PAGO,
                pago.idOperacion(), null, "PAG-" + pago.clavePago(), "Pago aplicado a la operación " + pago.numeroOperacion(), lineas), usuario);
    }

    @Override
    @Transactional
    public ResultadoAsiento registrarSolucionSalud(SolucionSaludContable solucion, String usuario) {
        if (solucion.estadoAnterior() == EstadoCartera.CASTIGADA || solucion.estadoAnterior() == EstadoCartera.CANCELADA) {
            throw new AsientoInvalidoException("Una operación " + solucion.estadoAnterior() + " no admite refinanciamiento ni reestructuración.");
        }
        BigDecimal capital = valor(solucion.capitalAnterior());
        BigDecimal interes = valor(solucion.interes());
        BigDecimal mora = valor(solucion.mora());
        BigDecimal seguro = valor(solucion.seguro());
        return asientoService.registrar(new AsientoNuevo(solucion.fecha(), TipoAsiento.RECLASIFICACION, solucion.idOperacion(), null,
                solucion.clave(), solucion.descripcion() + " de la operación " + solucion.numeroOperacion(),
                List.of(LineaNueva.debito(CodigoCuenta.CARTERA_POR_VENCER, "CAPITAL", capital.add(interes).add(mora).add(seguro)),
                        LineaNueva.credito(solucion.estadoAnterior().getCuentaCartera(), "CAPITAL", capital),
                        LineaNueva.credito(CodigoCuenta.INTERESES_POR_COBRAR, "INTERES", interes),
                        LineaNueva.credito(CodigoCuenta.INTERESES_MORA_POR_COBRAR, "MORA", mora),
                        LineaNueva.credito(CodigoCuenta.SEGUROS_POR_PAGAR, "SEGURO", seguro))), usuario);
    }

    @Override
    @Transactional
    public List<ResultadoAsiento> registrarDevengo(LocalDate fecha, Integer idCierre, BigDecimal interesReconocido,
            BigDecimal interesCuentasOrden, BigDecimal ajustesDevengo, String usuario) {
        List<ResultadoAsiento> resultados = new ArrayList<>();
        if (valor(interesReconocido).signum() > 0) {
            resultados.add(registrarPar(fecha, idCierre, TipoAsiento.DEVENGO, "DEV-" + fecha, "Devengo diario de intereses",
                    CodigoCuenta.INTERESES_POR_COBRAR, CodigoCuenta.INGRESOS_INTERESES, "INTERES", interesReconocido, usuario));
        }
        if (valor(interesCuentasOrden).signum() > 0) {
            resultados.add(registrarPar(fecha, idCierre, TipoAsiento.CUENTAS_ORDEN, "DEV-ORD-" + fecha,
                    "Interés de operaciones en no devengo", CodigoCuenta.INTERESES_EN_SUSPENSO,
                    CodigoCuenta.INTERESES_EN_SUSPENSO_CONTRA, "INTERES", interesCuentasOrden, usuario));
        }
        BigDecimal ajustes = valor(ajustesDevengo);
        if (ajustes.signum() > 0) {
            resultados.add(registrarPar(fecha, idCierre, TipoAsiento.AJUSTE_DEVENGO, "DEV-AJU-" + fecha, "Ajuste de devengo al vencimiento",
                    CodigoCuenta.INTERESES_POR_COBRAR, CodigoCuenta.INGRESOS_INTERESES, "AJUSTE", ajustes, usuario));
        } else if (ajustes.signum() < 0) {
            resultados.add(registrarPar(fecha, idCierre, TipoAsiento.AJUSTE_DEVENGO, "DEV-AJU-" + fecha, "Ajuste de devengo al vencimiento",
                    CodigoCuenta.INGRESOS_INTERESES, CodigoCuenta.INTERESES_POR_COBRAR, "AJUSTE", ajustes.negate(), usuario));
        }
        return resultados;
    }

    @Override
    @Transactional
    public List<ResultadoAsiento> registrarMora(LocalDate fecha, Integer idCierre, BigDecimal moraReconocida,
            BigDecimal moraCuentasOrden, String usuario) {
        List<ResultadoAsiento> resultados = new ArrayList<>();
        if (valor(moraReconocida).signum() > 0) {
            resultados.add(registrarPar(fecha, idCierre, TipoAsiento.MORA, "MOR-" + fecha, "Interés de mora del día",
                    CodigoCuenta.INTERESES_MORA_POR_COBRAR, CodigoCuenta.INGRESOS_MORA, "MORA", moraReconocida, usuario));
        }
        if (valor(moraCuentasOrden).signum() > 0) {
            resultados.add(registrarPar(fecha, idCierre, TipoAsiento.CUENTAS_ORDEN, "MOR-ORD-" + fecha,
                    "Interés de mora de operaciones en litigio", CodigoCuenta.INTERESES_MORA_EN_SUSPENSO,
                    CodigoCuenta.INTERESES_MORA_EN_SUSPENSO_CONTRA, "MORA", moraCuentasOrden, usuario));
        }
        return resultados;
    }

    @Override
    @Transactional
    public List<ResultadoAsiento> registrarCambioEstado(LocalDate fecha, Integer idCierre, Integer idOperacion,
            EstadoCartera estadoAnterior, EstadoCartera estadoNuevo, BigDecimal saldoCapital, String usuario) {
        BigDecimal saldo = valor(saldoCapital);
        if (saldo.signum() <= 0 || estadoAnterior == estadoNuevo || estadoAnterior == EstadoCartera.CASTIGADA
                || estadoAnterior == EstadoCartera.CANCELADA || estadoNuevo == EstadoCartera.CANCELADA) {
            return List.of();
        }
        String sufijo = idOperacion + "-" + fecha;
        if (estadoNuevo == EstadoCartera.CASTIGADA) {
            return List.of(
                    asientoService.registrar(new AsientoNuevo(fecha, TipoAsiento.CASTIGO, idOperacion, idCierre, "CAS-" + sufijo,
                            "Castigo de la operación con provisión del 100 %",
                            List.of(LineaNueva.debito(CodigoCuenta.PROVISIONES_CARTERA, "CAPITAL", saldo),
                                    LineaNueva.credito(estadoAnterior.getCuentaCartera(), "CAPITAL", saldo))), usuario),
                    registrarPar(fecha, idCierre, TipoAsiento.CUENTAS_ORDEN, "CAS-ORD-" + sufijo, "Saldo castigado en cuentas de orden",
                            CodigoCuenta.CARTERA_CASTIGADA, CodigoCuenta.CARTERA_CASTIGADA_CONTRA, "CAPITAL", saldo, usuario, idOperacion));
        }
        return List.of(asientoService.registrar(new AsientoNuevo(fecha, TipoAsiento.RECLASIFICACION, idOperacion, idCierre, "REC-" + estadoNuevo + "-" + sufijo,
                "Reclasificación de " + estadoAnterior + " a " + estadoNuevo,
                List.of(LineaNueva.debito(estadoNuevo.getCuentaCartera(), "CAPITAL", saldo),
                        LineaNueva.credito(estadoAnterior.getCuentaCartera(), "CAPITAL", saldo))), usuario));
    }

    private ResultadoAsiento registrarPar(LocalDate fecha, Integer idCierre, TipoAsiento tipo, String clave, String descripcion,
            CodigoCuenta cuentaDebito, CodigoCuenta cuentaCredito, String rubro, BigDecimal monto, String usuario) {
        return registrarPar(fecha, idCierre, tipo, clave, descripcion, cuentaDebito, cuentaCredito, rubro, monto, usuario, null);
    }

    private ResultadoAsiento registrarPar(LocalDate fecha, Integer idCierre, TipoAsiento tipo, String clave, String descripcion,
            CodigoCuenta cuentaDebito, CodigoCuenta cuentaCredito, String rubro, BigDecimal monto, String usuario, Integer idOperacion) {
        return asientoService.registrar(new AsientoNuevo(fecha, tipo, idOperacion, idCierre, clave, descripcion,
                List.of(LineaNueva.debito(cuentaDebito, rubro, monto), LineaNueva.credito(cuentaCredito, rubro, monto))), usuario);
    }

    private BigDecimal valor(BigDecimal monto) {
        return monto == null ? BigDecimal.ZERO : monto;
    }
}
