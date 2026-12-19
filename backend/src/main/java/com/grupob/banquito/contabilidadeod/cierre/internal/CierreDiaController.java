package com.grupob.banquito.contabilidadeod.cierre.internal;

import com.grupob.banquito.contabilidadeod.cierre.EstadoCierre;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analista/cierres-dia")
@Tag(name = "Cierre de día", description = "Ejecución y bitácora del cierre de día por etapas (RF-11 a RF-20)")
public class CierreDiaController {

    private final CierreDiaService cierreDiaService;

    public CierreDiaController(CierreDiaService cierreDiaService) {
        this.cierreDiaService = cierreDiaService;
    }

    @PostMapping
    @Operation(summary = "Ejecuta o reintenta el cierre de la fecha de negocio vigente")
    public ResponseEntity<RespuestaCierre> ejecutar(@RequestHeader("X-Identificacion") String cedulaAnalista) {
        RespuestaCierre respuesta = cierreDiaService.ejecutar(cedulaAnalista);
        HttpStatus estado = respuesta.estadoCierre() == EstadoCierre.COMPLETADO ? HttpStatus.CREATED : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(estado).body(respuesta);
    }

    @GetMapping
    @Operation(summary = "Lista los cierres de día, del más reciente al más antiguo")
    public Page<RespuestaCierre> listar(@PageableDefault(sort = "fechaNegocio", direction = Sort.Direction.DESC) Pageable paginacion) {
        return cierreDiaService.listar(paginacion);
    }

    @GetMapping("/{fechaNegocio}")
    @Operation(summary = "Obtiene la bitácora del cierre de una fecha de negocio")
    public RespuestaCierre obtener(@PathVariable LocalDate fechaNegocio) {
        return cierreDiaService.obtener(fechaNegocio);
    }
}
