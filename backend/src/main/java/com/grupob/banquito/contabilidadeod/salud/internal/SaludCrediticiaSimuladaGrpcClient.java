package com.grupob.banquito.contabilidadeod.salud.internal;

import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.contabilidadeod.salud.OperacionClasificada;
import com.grupob.banquito.contabilidadeod.salud.SaludCrediticiaNoDisponibleException;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Component
@ConditionalOnProperty(name = "contabilidadeod.integracion.saludcrediticia", havingValue = "simulada", matchIfMissing = true)
public class SaludCrediticiaSimuladaGrpcClient implements ConsultaSaludCrediticia {

    private static final String ARCHIVO_CLASIFICACION = "simulacion/clasificacion-cartera.json";

    private final JsonMapper jsonMapper;

    public SaludCrediticiaSimuladaGrpcClient(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public ResultadoEtapaSalud ejecutarEtapa(TipoEtapa etapa, LocalDate fecha, String usuario) {
        if (etapa == TipoEtapa.MORA) {
            return new ResultadoEtapaSalud(1, new BigDecimal("0.37"), new BigDecimal("1.18"), List.of());
        }
        return new ResultadoEtapaSalud(listarClasificacion(fecha, usuario).size(), BigDecimal.ZERO, BigDecimal.ZERO, List.of());
    }

    @Override
    public List<OperacionClasificada> listarClasificacion(LocalDate fecha, String usuario) {
        try (InputStream entrada = new ClassPathResource(ARCHIVO_CLASIFICACION).getInputStream()) {
            return jsonMapper.readValue(entrada, new TypeReference<List<OperacionClasificada>>() {
            });
        } catch (IOException excepcion) {
            throw new SaludCrediticiaNoDisponibleException("No se encontró la clasificación simulada de Salud Crediticia.");
        }
    }
}
