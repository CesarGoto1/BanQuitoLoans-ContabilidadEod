package com.grupob.banquito.contabilidadeod.salud.internal;

import com.grupob.banquito.contabilidadeod.salud.ClasificacionCarteraService;
import com.grupob.banquito.contabilidadeod.salud.OperacionClasificada;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ClasificacionCarteraServiceImpl implements ClasificacionCarteraService {

    private final ConsultaSaludCrediticia consultaSaludCrediticia;

    public ClasificacionCarteraServiceImpl(ConsultaSaludCrediticia consultaSaludCrediticia) {
        this.consultaSaludCrediticia = consultaSaludCrediticia;
    }

    @Override
    public List<OperacionClasificada> listar(LocalDate fecha, String usuario) {
        return consultaSaludCrediticia.listarClasificacion(fecha, usuario);
    }
}
