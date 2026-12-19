package com.grupob.banquito.contabilidadeod.cierre.internal;

import com.grupob.banquito.contabilidadeod.cierre.EstadoCierre;
import com.grupob.banquito.contabilidadeod.cierre.EstadoEjecucion;
import com.grupob.banquito.contabilidadeod.cierre.ResultadoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.contabilidadeod.fechanegocio.FechaNegocioService;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RegistroCierre {

    private static final int LARGO_MAXIMO_TEXTO = 4000;

    private final CierreDiaRepository cierreDiaRepository;
    private final EtapaCierreRepository etapaCierreRepository;
    private final EjecucionEtapaRepository ejecucionEtapaRepository;
    private final FechaNegocioService fechaNegocioService;

    public RegistroCierre(CierreDiaRepository cierreDiaRepository, EtapaCierreRepository etapaCierreRepository,
            EjecucionEtapaRepository ejecucionEtapaRepository, FechaNegocioService fechaNegocioService) {
        this.cierreDiaRepository = cierreDiaRepository;
        this.etapaCierreRepository = etapaCierreRepository;
        this.ejecucionEtapaRepository = ejecucionEtapaRepository;
        this.fechaNegocioService = fechaNegocioService;
    }

    @Transactional
    public CierreDia iniciar(LocalDate fecha, String usuario) {
        if (cierreDiaRepository.existsByEstadoCierreAndFechaNegocioNot(EstadoCierre.EN_PROCESO, fecha)) {
            throw new CierreNoPermitidoException("Hay otro cierre de día en curso; espere a que termine.");
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        Optional<CierreDia> existente = cierreDiaRepository.findByFechaNegocio(fecha);
        if (existente.isPresent()) {
            CierreDia cierre = existente.get();
            if (cierre.getEstadoCierre() == EstadoCierre.COMPLETADO) {
                throw new CierreNoPermitidoException("El día " + fecha + " ya fue cerrado y no puede procesarse de nuevo.");
            }
            if (cierre.getEstadoCierre() == EstadoCierre.EN_PROCESO) {
                throw new CierreNoPermitidoException("El cierre del día " + fecha + " ya está en curso.");
            }
            cierre.setEstadoCierre(EstadoCierre.EN_PROCESO);
            cierre.setIntentos(cierre.getIntentos() + 1);
            cierre.setMensajeError(null);
            cierre.setUsuarioModificacion(usuario);
            cierre.setFechaModificacion(ahora);
            return cierreDiaRepository.save(cierre);
        }
        CierreDia cierre = new CierreDia();
        cierre.setFechaNegocio(fecha);
        cierre.setEstadoCierre(EstadoCierre.EN_PROCESO);
        cierre.setIntentos(1);
        cierre.setIniciadoEn(ahora);
        cierre.setVersionIntegridad(0);
        cierre.setUsuarioCreacion(usuario);
        cierre.setFechaCreacion(ahora);
        CierreDia guardado = cierreDiaRepository.save(cierre);
        for (TipoEtapa etapa : TipoEtapa.values()) {
            EtapaCierre registro = new EtapaCierre();
            registro.setIdCierre(guardado.getIdCierre());
            registro.setEtapa(etapa);
            registro.setOrden(etapa.getOrden());
            registro.setClaveIdempotencia("EOD-" + fecha + "-" + etapa.name());
            registro.setUsuarioCreacion(usuario);
            registro.setFechaCreacion(ahora);
            etapaCierreRepository.save(registro);
        }
        return guardado;
    }

    @Transactional(readOnly = true)
    public boolean etapaExitosa(Integer idCierre, TipoEtapa etapa) {
        return ejecucionEtapaRepository.existsByIdCierreAndEtapaAndEstado(idCierre, etapa, EstadoEjecucion.EXITOSA);
    }

    @Transactional
    public EjecucionEtapa iniciarEjecucion(Integer idCierre, TipoEtapa etapa, String usuario) {
        EtapaCierre etapaCierre = etapaCierreRepository.findByIdCierreAndEtapa(idCierre, etapa)
                .orElseThrow(() -> new IllegalStateException("El cierre no tiene registrada la etapa " + etapa + "."));
        OffsetDateTime ahora = OffsetDateTime.now();
        EjecucionEtapa ejecucion = new EjecucionEtapa();
        ejecucion.setIdCierre(idCierre);
        ejecucion.setEtapa(etapa);
        ejecucion.setIntento((int) ejecucionEtapaRepository.countByIdCierreAndEtapa(idCierre, etapa) + 1);
        ejecucion.setEstado(EstadoEjecucion.EN_PROCESO);
        ejecucion.setIniciadoEn(ahora);
        ejecucion.setClaveIdempotencia(etapaCierre.getClaveIdempotencia());
        ejecucion.setUsuarioCreacion(usuario);
        ejecucion.setFechaCreacion(ahora);
        return ejecucionEtapaRepository.save(ejecucion);
    }

    @Transactional
    public void marcarExitosa(EjecucionEtapa ejecucion, ResultadoEtapa resultado, String usuario) {
        OffsetDateTime ahora = OffsetDateTime.now();
        ejecucion.setEstado(EstadoEjecucion.EXITOSA);
        ejecucion.setConfirmadoPorServicio(resultado.servicio());
        ejecucion.setResultado(recortar(resultado.resumen()));
        ejecucion.setFinalizadoEn(ahora);
        ejecucion.setUsuarioModificacion(usuario);
        ejecucion.setFechaModificacion(ahora);
        ejecucionEtapaRepository.save(ejecucion);
    }

    @Transactional
    public void marcarFallida(Integer idCierre, EjecucionEtapa ejecucion, String mensaje, String usuario) {
        OffsetDateTime ahora = OffsetDateTime.now();
        String detalle = recortar("Etapa " + ejecucion.getEtapa() + ": " + mensaje);
        ejecucion.setEstado(EstadoEjecucion.FALLIDA);
        ejecucion.setMensajeError(detalle);
        ejecucion.setFinalizadoEn(ahora);
        ejecucion.setUsuarioModificacion(usuario);
        ejecucion.setFechaModificacion(ahora);
        ejecucionEtapaRepository.save(ejecucion);
        CierreDia cierre = obtener(idCierre);
        cierre.setEstadoCierre(EstadoCierre.FALLIDO);
        cierre.setMensajeError(detalle);
        cierre.setUsuarioModificacion(usuario);
        cierre.setFechaModificacion(ahora);
        cierreDiaRepository.save(cierre);
    }

    @Transactional
    public void completar(Integer idCierre, String usuario) {
        OffsetDateTime ahora = OffsetDateTime.now();
        CierreDia cierre = obtener(idCierre);
        cierre.setEstadoCierre(EstadoCierre.COMPLETADO);
        cierre.setTerminadoEn(ahora);
        cierre.setMensajeError(null);
        cierre.setUsuarioModificacion(usuario);
        cierre.setFechaModificacion(ahora);
        cierreDiaRepository.save(cierre);
        fechaNegocioService.avanzar(cierre.getFechaNegocio(), usuario);
    }

    private CierreDia obtener(Integer idCierre) {
        return cierreDiaRepository.findById(idCierre)
                .orElseThrow(() -> new CierreNoEncontradoException("No existe el cierre " + idCierre + "."));
    }

    private String recortar(String texto) {
        if (texto == null) {
            return "Sin detalle.";
        }
        return texto.length() > LARGO_MAXIMO_TEXTO ? texto.substring(0, LARGO_MAXIMO_TEXTO) : texto;
    }
}
