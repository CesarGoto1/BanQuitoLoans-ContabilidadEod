package com.grupob.banquito.contabilidadeod.contabilidad.internal;

import com.grupob.banquito.contabilidadeod.contabilidad.TipoAsiento;
import java.time.LocalDate;

public record RespuestaAsiento(
        Integer idAsiento,
        LocalDate fechaAsiento,
        TipoAsiento tipoAsiento,
        Integer idOperacion,
        Integer idCierre,
        String claveIdempotencia,
        String descripcion) {

    public static RespuestaAsiento desde(AsientoContable asiento) {
        return new RespuestaAsiento(asiento.getIdAsiento(), asiento.getFechaAsiento(), asiento.getTipoAsiento(),
                asiento.getIdOperacion(), asiento.getIdCierre(), asiento.getClaveIdempotencia(), asiento.getDescripcion());
    }
}
