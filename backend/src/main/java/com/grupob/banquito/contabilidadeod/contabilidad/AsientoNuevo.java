package com.grupob.banquito.contabilidadeod.contabilidad;

import java.time.LocalDate;
import java.util.List;

public record AsientoNuevo(
        LocalDate fecha,
        TipoAsiento tipoAsiento,
        Integer idOperacion,
        Integer idCierre,
        String claveIdempotencia,
        String descripcion,
        List<LineaNueva> lineas) {
}
