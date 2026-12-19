package com.grupob.banquito.contabilidadeod.contabilidad.internal;

import com.grupob.banquito.contabilidadeod.contabilidad.AsientoService;
import com.grupob.banquito.contabilidadeod.contabilidad.CuadreDia;
import com.grupob.banquito.contabilidadeod.contabilidad.TipoAsiento;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analista")
@Tag(name = "Contabilidad", description = "Plan de cuentas, asientos contables y cuadre diario (RF-19, sección 2.12)")
public class ContabilidadController {

    private final AsientoService asientoService;
    private final CuentaContableRepository cuentaContableRepository;
    private final AsientoContableRepository asientoContableRepository;
    private final LineaAsientoRepository lineaAsientoRepository;

    public ContabilidadController(AsientoService asientoService, CuentaContableRepository cuentaContableRepository,
            AsientoContableRepository asientoContableRepository, LineaAsientoRepository lineaAsientoRepository) {
        this.asientoService = asientoService;
        this.cuentaContableRepository = cuentaContableRepository;
        this.asientoContableRepository = asientoContableRepository;
        this.lineaAsientoRepository = lineaAsientoRepository;
    }

    @GetMapping("/cuentas-contables")
    @Operation(summary = "Lista el plan de cuentas contables")
    public Page<RespuestaCuentaContable> listarCuentas(Pageable paginacion) {
        return cuentaContableRepository.findAll(paginacion).map(RespuestaCuentaContable::desde);
    }

    @GetMapping("/asientos")
    @Operation(summary = "Lista los asientos contables de una fecha, opcionalmente por tipo")
    public Page<RespuestaAsiento> listarAsientos(@RequestParam LocalDate fecha, @RequestParam(required = false) TipoAsiento tipo,
            @PageableDefault(sort = "idAsiento") Pageable paginacion) {
        Page<AsientoContable> asientos = tipo == null
                ? asientoContableRepository.findByFechaAsiento(fecha, paginacion)
                : asientoContableRepository.findByFechaAsientoAndTipoAsiento(fecha, tipo, paginacion);
        return asientos.map(RespuestaAsiento::desde);
    }

    @GetMapping("/asientos/{idAsiento}")
    @Operation(summary = "Obtiene un asiento contable con sus líneas")
    public RespuestaAsientoDetalle obtenerAsiento(@PathVariable Integer idAsiento) {
        AsientoContable asiento = asientoContableRepository.findById(idAsiento)
                .orElseThrow(() -> new AsientoNoEncontradoException("No existe el asiento contable " + idAsiento + "."));
        return new RespuestaAsientoDetalle(RespuestaAsiento.desde(asiento),
                lineaAsientoRepository.findByIdAsientoOrderByNumero(idAsiento).stream().map(RespuestaLineaAsiento::desde).toList());
    }

    @GetMapping("/cuadre")
    @Operation(summary = "Muestra el cuadre contable de un día: débitos y créditos por cuenta")
    public CuadreDia obtenerCuadre(@RequestParam LocalDate fecha) {
        return asientoService.obtenerCuadre(fecha);
    }
}
