package com.grupob.banquito.contabilidadeod.fechanegocio.internal;

import com.grupob.banquito.contabilidadeod.fechanegocio.FechaNegocioNoDisponibleException;
import com.grupob.banquito.contabilidadeod.fechanegocio.FechaNegocioService;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FechaNegocioServiceImpl implements FechaNegocioService {

    private final FechaNegocioRepository fechaNegocioRepository;

    public FechaNegocioServiceImpl(FechaNegocioRepository fechaNegocioRepository) {
        this.fechaNegocioRepository = fechaNegocioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public LocalDate obtenerFechaActual() {
        return obtenerRegistro().getFecha();
    }

    @Override
    @Transactional
    public LocalDate avanzar(LocalDate fechaCerrada, String usuario) {
        FechaNegocio registro = obtenerRegistro();
        if (!registro.getFecha().equals(fechaCerrada)) {
            throw new IllegalStateException("La fecha de negocio vigente es " + registro.getFecha()
                    + " y no coincide con el día cerrado " + fechaCerrada + ".");
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        registro.setFecha(fechaCerrada.plusDays(1));
        registro.setActualizadoEn(ahora);
        registro.setUsuarioModificacion(usuario);
        registro.setFechaModificacion(ahora);
        return fechaNegocioRepository.save(registro).getFecha();
    }

    private FechaNegocio obtenerRegistro() {
        return fechaNegocioRepository.findBySingletonTrue()
                .orElseThrow(() -> new FechaNegocioNoDisponibleException("La fecha de negocio no está configurada."));
    }
}
