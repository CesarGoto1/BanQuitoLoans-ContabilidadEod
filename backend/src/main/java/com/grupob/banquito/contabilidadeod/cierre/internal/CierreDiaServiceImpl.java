package com.grupob.banquito.contabilidadeod.cierre.internal;

import com.grupob.banquito.contabilidadeod.cierre.ContextoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.EjecutorEtapa;
import com.grupob.banquito.contabilidadeod.cierre.EtapaNoDisponibleException;
import com.grupob.banquito.contabilidadeod.cierre.ResultadoEtapa;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.contabilidadeod.fechanegocio.FechaNegocioService;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CierreDiaServiceImpl implements CierreDiaService {

    private final RegistroCierre registroCierre;
    private final FechaNegocioService fechaNegocioService;
    private final CierreDiaRepository cierreDiaRepository;
    private final EjecucionEtapaRepository ejecucionEtapaRepository;
    private final Map<TipoEtapa, EjecutorEtapa> ejecutores = new EnumMap<>(TipoEtapa.class);

    public CierreDiaServiceImpl(RegistroCierre registroCierre, FechaNegocioService fechaNegocioService,
            CierreDiaRepository cierreDiaRepository, EjecucionEtapaRepository ejecucionEtapaRepository, List<EjecutorEtapa> ejecutores) {
        this.registroCierre = registroCierre;
        this.fechaNegocioService = fechaNegocioService;
        this.cierreDiaRepository = cierreDiaRepository;
        this.ejecucionEtapaRepository = ejecucionEtapaRepository;
        ejecutores.forEach(ejecutor -> this.ejecutores.put(ejecutor.etapa(), ejecutor));
    }

    @Override
    public RespuestaCierre ejecutar(String usuario) {
        LocalDate fecha = fechaNegocioService.obtenerFechaActual();
        CierreDia cierre = registroCierre.iniciar(fecha, usuario);
        ContextoEtapa contexto = new ContextoEtapa(cierre.getIdCierre(), fecha, usuario);
        for (TipoEtapa etapa : TipoEtapa.values()) {
            if (registroCierre.etapaExitosa(cierre.getIdCierre(), etapa)) {
                continue;
            }
            EjecucionEtapa ejecucion = registroCierre.iniciarEjecucion(cierre.getIdCierre(), etapa, usuario);
            try {
                ResultadoEtapa resultado = obtenerEjecutor(etapa).ejecutar(contexto);
                registroCierre.marcarExitosa(ejecucion, resultado, usuario);
            } catch (RuntimeException excepcion) {
                registroCierre.marcarFallida(cierre.getIdCierre(), ejecucion, mensaje(excepcion), usuario);
                return obtener(fecha);
            }
        }
        registroCierre.completar(cierre.getIdCierre(), usuario);
        return obtener(fecha);
    }

    @Override
    @Transactional(readOnly = true)
    public RespuestaCierre obtener(LocalDate fechaNegocio) {
        CierreDia cierre = cierreDiaRepository.findByFechaNegocio(fechaNegocio)
                .orElseThrow(() -> new CierreNoEncontradoException("No existe un cierre para la fecha " + fechaNegocio + "."));
        return convertir(cierre);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RespuestaCierre> listar(Pageable paginacion) {
        return cierreDiaRepository.findAll(paginacion).map(this::convertir);
    }

    private RespuestaCierre convertir(CierreDia cierre) {
        return RespuestaCierre.desde(cierre, ejecucionEtapaRepository.findByIdCierreOrderByIdEjecucion(cierre.getIdCierre()).stream()
                .map(RespuestaEjecucionEtapa::desde)
                .toList());
    }

    private EjecutorEtapa obtenerEjecutor(TipoEtapa etapa) {
        EjecutorEtapa ejecutor = ejecutores.get(etapa);
        if (ejecutor == null) {
            throw new EtapaNoDisponibleException("La etapa " + etapa + " todavía no está implementada en este microservicio.");
        }
        return ejecutor;
    }

    private String mensaje(RuntimeException excepcion) {
        return excepcion.getMessage() == null ? excepcion.getClass().getSimpleName() : excepcion.getMessage();
    }
}
