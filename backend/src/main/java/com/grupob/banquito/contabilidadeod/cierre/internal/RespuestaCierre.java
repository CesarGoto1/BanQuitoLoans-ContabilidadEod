package com.grupob.banquito.contabilidadeod.cierre.internal;

import com.grupob.banquito.contabilidadeod.cierre.EstadoCierre;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record RespuestaCierre(
        Integer idCierre,
        LocalDate fechaNegocio,
        EstadoCierre estadoCierre,
        Integer intentos,
        OffsetDateTime iniciadoEn,
        OffsetDateTime terminadoEn,
        Long duracionMilisegundos,
        String mensajeError,
        List<RespuestaEjecucionEtapa> ejecuciones) {

    public static RespuestaCierre desde(CierreDia cierre, List<RespuestaEjecucionEtapa> ejecuciones) {
        Long duracion = cierre.getTerminadoEn() == null ? null
                : Duration.between(cierre.getIniciadoEn(), cierre.getTerminadoEn()).toMillis();
        return new RespuestaCierre(cierre.getIdCierre(), cierre.getFechaNegocio(), cierre.getEstadoCierre(), cierre.getIntentos(),
                cierre.getIniciadoEn(), cierre.getTerminadoEn(), duracion, cierre.getMensajeError(), ejecuciones);
    }
}
