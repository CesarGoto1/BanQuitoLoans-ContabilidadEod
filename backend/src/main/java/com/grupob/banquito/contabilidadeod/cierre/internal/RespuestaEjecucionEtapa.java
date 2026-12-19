package com.grupob.banquito.contabilidadeod.cierre.internal;

import com.grupob.banquito.contabilidadeod.cierre.EstadoEjecucion;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import java.time.Duration;
import java.time.OffsetDateTime;

public record RespuestaEjecucionEtapa(
        TipoEtapa etapa,
        Integer intento,
        EstadoEjecucion estado,
        String confirmadoPorServicio,
        OffsetDateTime iniciadoEn,
        OffsetDateTime finalizadoEn,
        Long duracionMilisegundos,
        String resultado,
        String mensajeError) {

    public static RespuestaEjecucionEtapa desde(EjecucionEtapa ejecucion) {
        Long duracion = ejecucion.getFinalizadoEn() == null ? null
                : Duration.between(ejecucion.getIniciadoEn(), ejecucion.getFinalizadoEn()).toMillis();
        return new RespuestaEjecucionEtapa(ejecucion.getEtapa(), ejecucion.getIntento(), ejecucion.getEstado(),
                ejecucion.getConfirmadoPorServicio(), ejecucion.getIniciadoEn(), ejecucion.getFinalizadoEn(), duracion,
                ejecucion.getResultado(), ejecucion.getMensajeError());
    }
}
