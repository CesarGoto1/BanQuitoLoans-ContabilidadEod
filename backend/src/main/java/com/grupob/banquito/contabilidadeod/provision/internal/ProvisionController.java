package com.grupob.banquito.contabilidadeod.provision.internal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Provisiones", description = "Provisión de cartera por operación y su variación diaria (RF-19)")
public class ProvisionController {

    private final ProvisionService provisionService;

    public ProvisionController(ProvisionService provisionService) {
        this.provisionService = provisionService;
    }

    @GetMapping("/api/analista/provisiones")
    @Operation(summary = "Lista las provisiones de cartera de una fecha de negocio")
    public Page<RespuestaProvision> listar(@RequestParam LocalDate fecha,
            @PageableDefault(sort = "idOperacion") Pageable paginacion) {
        return provisionService.listar(fecha, paginacion);
    }
}
