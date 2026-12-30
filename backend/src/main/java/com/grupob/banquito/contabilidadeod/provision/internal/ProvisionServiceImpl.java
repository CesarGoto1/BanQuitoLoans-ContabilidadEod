package com.grupob.banquito.contabilidadeod.provision.internal;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import com.grupob.banquito.contabilidadeod.contabilidad.AsientoNuevo;
import com.grupob.banquito.contabilidadeod.contabilidad.AsientoService;
import com.grupob.banquito.contabilidadeod.contabilidad.CodigoCuenta;
import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import com.grupob.banquito.contabilidadeod.contabilidad.LineaNueva;
import com.grupob.banquito.contabilidadeod.contabilidad.TipoAsiento;
import com.grupob.banquito.contabilidadeod.provision.ConsultaProvisiones;
import com.grupob.banquito.contabilidadeod.salud.ClasificacionCarteraService;
import com.grupob.banquito.contabilidadeod.salud.OperacionClasificada;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProvisionServiceImpl implements ProvisionService, ConsultaProvisiones {

    private static final String RUBRO = "PROVISION";

    private final ClasificacionCarteraService clasificacionCarteraService;
    private final ProvisionCarteraRepository provisionCarteraRepository;
    private final AsientoService asientoService;

    public ProvisionServiceImpl(ClasificacionCarteraService clasificacionCarteraService,
            ProvisionCarteraRepository provisionCarteraRepository, AsientoService asientoService) {
        this.clasificacionCarteraService = clasificacionCarteraService;
        this.provisionCarteraRepository = provisionCarteraRepository;
        this.asientoService = asientoService;
    }

    @Override
    @Transactional
    public ResultadoProvision calcular(ContextoEtapa contexto) {
        LocalDate fecha = contexto.fecha();
        Set<Integer> procesadas = new HashSet<>();
        int operaciones = 0;
        BigDecimal provisionTotal = BigDecimal.ZERO;
        BigDecimal variacionTotal = BigDecimal.ZERO;
        List<OperacionClasificada> clasificadas = clasificacionCarteraService.listar(fecha, contexto.usuario());
        Map<Integer, ProvisionCartera> anteriores = new HashMap<>();
        for (ProvisionCartera previa : provisionCarteraRepository.listarUltimasAntesDe(fecha)) {
            anteriores.put(previa.getIdOperacion(), previa);
        }
        Map<Integer, ProvisionCartera> delDia = new HashMap<>();
        for (ProvisionCartera existente : provisionCarteraRepository.listarPorFecha(fecha)) {
            delDia.put(existente.getIdOperacion(), existente);
        }
        List<ProvisionCartera> porGuardar = new ArrayList<>();
        for (OperacionClasificada operacion : clasificadas) {
            procesadas.add(operacion.idOperacion());
            Optional<ProvisionCartera> anterior = Optional.ofNullable(anteriores.get(operacion.idOperacion()));
            boolean cancelada = operacion.estadoCartera() == EstadoCartera.CANCELADA;
            if (cancelada && anterior.map(ProvisionCartera::getProvision).orElse(BigDecimal.ZERO).signum() == 0) {
                continue;
            }
            BigDecimal saldo = cancelada ? BigDecimal.ZERO : redondear(operacion.saldoCapital());
            BigDecimal porcentaje = cancelada ? BigDecimal.ZERO : operacion.porcentajeProvision();
            BigDecimal provision = redondear(saldo.multiply(porcentaje));
            BigDecimal variacion = variacion(provision, anterior, operacion.estadoCartera() == EstadoCartera.CASTIGADA);
            porGuardar.add(preparar(delDia, operacion.idOperacion(), fecha, saldo, porcentaje, provision, variacion, contexto.usuario()));
            operaciones++;
            provisionTotal = provisionTotal.add(provision);
            variacionTotal = variacionTotal.add(variacion);
        }
        for (ProvisionCartera previa : provisionCarteraRepository.findByFechaNegocio(fecha.minusDays(1), Pageable.unpaged())) {
            if (procesadas.contains(previa.getIdOperacion()) || previa.getProvision().signum() == 0) {
                continue;
            }
            BigDecimal variacion = variacion(BigDecimal.ZERO.setScale(2), Optional.of(previa), false);
            porGuardar.add(preparar(delDia, previa.getIdOperacion(), fecha, BigDecimal.ZERO.setScale(2), BigDecimal.ZERO,
                    BigDecimal.ZERO.setScale(2), variacion, contexto.usuario()));
            operaciones++;
            variacionTotal = variacionTotal.add(variacion);
        }
        provisionCarteraRepository.saveAll(porGuardar);
        Integer idAsiento = registrarAsiento(contexto, variacionTotal);
        return new ResultadoProvision(fecha, operaciones, provisionTotal, variacionTotal, idAsiento);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RespuestaProvision> listar(LocalDate fechaNegocio, Pageable paginacion) {
        return provisionCarteraRepository.findByFechaNegocio(fechaNegocio, paginacion).map(RespuestaProvision::desde);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, BigDecimal> provisionesPorOperacion(LocalDate fechaNegocio) {
        Map<Integer, BigDecimal> provisiones = new HashMap<>();
        for (ProvisionCartera provision : provisionCarteraRepository.findByFechaNegocio(fechaNegocio, Pageable.unpaged())) {
            provisiones.put(provision.getIdOperacion(), provision.getProvision());
        }
        return provisiones;
    }

    private BigDecimal variacion(BigDecimal provision, Optional<ProvisionCartera> anterior, boolean castigada) {
        BigDecimal variacion = provision.subtract(anterior.map(ProvisionCartera::getProvision).orElse(BigDecimal.ZERO));
        boolean consumida = castigada || anterior.map(previa -> previa.getPorcentaje().compareTo(BigDecimal.ONE) >= 0).orElse(false);
        if (variacion.signum() < 0 && consumida) {
            return BigDecimal.ZERO.setScale(2);
        }
        return variacion;
    }

    private ProvisionCartera preparar(Map<Integer, ProvisionCartera> delDia, Integer idOperacion, LocalDate fecha, BigDecimal saldo,
            BigDecimal porcentaje, BigDecimal provision, BigDecimal variacion, String usuario) {
        OffsetDateTime ahora = OffsetDateTime.now();
        ProvisionCartera registro = delDia.get(idOperacion);
        if (registro == null) {
            registro = new ProvisionCartera();
            registro.setIdOperacion(idOperacion);
            registro.setFechaNegocio(fecha);
            registro.setUsuarioCreacion(usuario);
            registro.setFechaCreacion(ahora);
            delDia.put(idOperacion, registro);
        } else {
            registro.setUsuarioModificacion(usuario);
            registro.setFechaModificacion(ahora);
        }
        registro.setSaldoBase(saldo);
        registro.setPorcentaje(porcentaje);
        registro.setProvision(provision);
        registro.setVariacion(variacion);
        return registro;
    }

    private Integer registrarAsiento(ContextoEtapa contexto, BigDecimal variacionTotal) {
        if (variacionTotal.signum() == 0) {
            return null;
        }
        BigDecimal valor = variacionTotal.abs();
        List<LineaNueva> lineas = variacionTotal.signum() > 0
                ? List.of(LineaNueva.debito(CodigoCuenta.GASTO_PROVISIONES, RUBRO, valor),
                        LineaNueva.credito(CodigoCuenta.PROVISIONES_CARTERA, RUBRO, valor))
                : List.of(LineaNueva.debito(CodigoCuenta.PROVISIONES_CARTERA, RUBRO, valor),
                        LineaNueva.credito(CodigoCuenta.GASTO_PROVISIONES, RUBRO, valor));
        return asientoService.registrar(new AsientoNuevo(contexto.fecha(), TipoAsiento.PROVISION, null, contexto.idCierre(),
                "PRO-" + contexto.fecha(), "Variación diaria de provisiones de cartera", lineas), contexto.usuario()).idAsiento();
    }

    private BigDecimal redondear(BigDecimal valor) {
        return (valor == null ? BigDecimal.ZERO : valor).setScale(2, RoundingMode.HALF_UP);
    }
}
