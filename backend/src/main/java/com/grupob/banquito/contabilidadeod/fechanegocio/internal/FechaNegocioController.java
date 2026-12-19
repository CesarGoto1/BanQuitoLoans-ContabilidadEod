package com.grupob.banquito.contabilidadeod.fechanegocio.internal;

import com.grupob.banquito.contabilidadeod.fechanegocio.FechaNegocioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Fecha de negocio", description = "Fecha contable vigente del core de préstamos (RF-11)")
public class FechaNegocioController {

    private final FechaNegocioService fechaNegocioService;

    public FechaNegocioController(FechaNegocioService fechaNegocioService) {
        this.fechaNegocioService = fechaNegocioService;
    }

    @GetMapping("/api/fecha-negocio")
    @Operation(summary = "Obtiene la fecha de negocio vigente")
    public RespuestaFechaNegocio obtener() {
        return new RespuestaFechaNegocio(fechaNegocioService.obtenerFechaActual());
    }
}
