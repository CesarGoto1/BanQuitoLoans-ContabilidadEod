package com.grupob.banquito.contabilidadeod.contabilidad.internal;

import com.grupob.banquito.contabilidadeod.contabilidad.AsientoInvalidoException;
import com.grupob.banquito.contabilidadeod.contabilidad.AsientoNuevo;
import com.grupob.banquito.contabilidadeod.contabilidad.AsientoService;
import com.grupob.banquito.contabilidadeod.contabilidad.CodigoCuenta;
import com.grupob.banquito.contabilidadeod.contabilidad.CuadreDia;
import com.grupob.banquito.contabilidadeod.contabilidad.LineaNueva;
import com.grupob.banquito.contabilidadeod.contabilidad.MovimientoCuenta;
import com.grupob.banquito.contabilidadeod.contabilidad.ResultadoAsiento;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AsientoServiceImpl implements AsientoService {

    private final AsientoContableRepository asientoContableRepository;
    private final LineaAsientoRepository lineaAsientoRepository;
    private final CuentaContableRepository cuentaContableRepository;

    public AsientoServiceImpl(AsientoContableRepository asientoContableRepository, LineaAsientoRepository lineaAsientoRepository,
            CuentaContableRepository cuentaContableRepository) {
        this.asientoContableRepository = asientoContableRepository;
        this.lineaAsientoRepository = lineaAsientoRepository;
        this.cuentaContableRepository = cuentaContableRepository;
    }

    @Override
    @Transactional
    public ResultadoAsiento registrar(AsientoNuevo asiento, String usuario) {
        Optional<AsientoContable> existente = asientoContableRepository.findByClaveIdempotencia(asiento.claveIdempotencia());
        if (existente.isPresent()) {
            return convertir(existente.get(), lineaAsientoRepository.findByIdAsientoOrderByNumero(existente.get().getIdAsiento()), true);
        }
        List<LineaNueva> lineas = normalizar(asiento.lineas());
        validar(lineas);
        OffsetDateTime ahora = OffsetDateTime.now();
        AsientoContable registro = new AsientoContable();
        registro.setFechaAsiento(asiento.fecha());
        registro.setTipoAsiento(asiento.tipoAsiento());
        registro.setIdOperacion(asiento.idOperacion());
        registro.setIdCierre(asiento.idCierre());
        registro.setClaveIdempotencia(asiento.claveIdempotencia());
        registro.setDescripcion(asiento.descripcion());
        registro.setCreadoEn(ahora);
        registro.setVersionIntegridad(0);
        registro.setUsuarioCreacion(usuario);
        registro.setFechaCreacion(ahora);
        AsientoContable guardado = asientoContableRepository.save(registro);
        int numero = 1;
        List<LineaAsiento> guardadas = new ArrayList<>();
        for (LineaNueva linea : lineas) {
            LineaAsiento detalle = new LineaAsiento();
            detalle.setIdAsiento(guardado.getIdAsiento());
            detalle.setNumero(numero++);
            detalle.setCuentaCodigo(linea.cuenta().name());
            detalle.setRubro(linea.rubro());
            detalle.setDebito(linea.debito());
            detalle.setCredito(linea.credito());
            detalle.setUsuarioCreacion(usuario);
            detalle.setFechaCreacion(ahora);
            guardadas.add(lineaAsientoRepository.save(detalle));
        }
        return convertir(guardado, guardadas, false);
    }

    @Override
    @Transactional(readOnly = true)
    public CuadreDia obtenerCuadre(LocalDate fecha) {
        List<MovimientoCuenta> cuentas = lineaAsientoRepository.totalizarPorCuenta(fecha).stream()
                .map(total -> new MovimientoCuenta(total.cuentaCodigo(), total.debito(), total.credito()))
                .toList();
        BigDecimal debito = cuentas.stream().map(MovimientoCuenta::debito).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credito = cuentas.stream().map(MovimientoCuenta::credito).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CuadreDia(fecha, debito, credito, debito.compareTo(credito) == 0, cuentas);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal obtenerSaldo(CodigoCuenta cuenta, LocalDate hasta) {
        return lineaAsientoRepository.calcularSaldo(cuenta.name(), hasta);
    }

    private List<LineaNueva> normalizar(List<LineaNueva> lineas) {
        if (lineas == null) {
            return List.of();
        }
        return lineas.stream()
                .map(linea -> new LineaNueva(linea.cuenta(), linea.rubro(), redondear(linea.debito()), redondear(linea.credito())))
                .filter(linea -> linea.debito().signum() != 0 || linea.credito().signum() != 0)
                .toList();
    }

    private void validar(List<LineaNueva> lineas) {
        if (lineas.size() < 2) {
            throw new AsientoInvalidoException("El asiento debe tener al menos una línea al débito y una al crédito.");
        }
        BigDecimal debito = BigDecimal.ZERO;
        BigDecimal credito = BigDecimal.ZERO;
        for (LineaNueva linea : lineas) {
            if (linea.debito().signum() < 0 || linea.credito().signum() < 0
                    || (linea.debito().signum() > 0 && linea.credito().signum() > 0)) {
                throw new AsientoInvalidoException("Cada línea debe tener un valor positivo solo al débito o solo al crédito.");
            }
            if (!cuentaContableRepository.existsByCodigo(linea.cuenta().name())) {
                throw new AsientoInvalidoException("La cuenta contable " + linea.cuenta().name() + " no existe en el plan de cuentas.");
            }
            debito = debito.add(linea.debito());
            credito = credito.add(linea.credito());
        }
        if (debito.compareTo(credito) != 0) {
            throw new AsientoInvalidoException("El asiento no cuadra: débitos USD " + debito.toPlainString()
                    + " y créditos USD " + credito.toPlainString() + ".");
        }
    }

    private BigDecimal redondear(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO.setScale(2) : valor.setScale(2, RoundingMode.HALF_UP);
    }

    private ResultadoAsiento convertir(AsientoContable asiento, List<LineaAsiento> lineas, boolean repetido) {
        BigDecimal debito = lineas.stream().map(LineaAsiento::getDebito).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credito = lineas.stream().map(LineaAsiento::getCredito).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ResultadoAsiento(asiento.getIdAsiento(), asiento.getTipoAsiento(), debito, credito, repetido);
    }
}
