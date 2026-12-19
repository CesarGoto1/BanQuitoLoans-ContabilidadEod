package com.grupob.banquito.contabilidadeod.recaudacion.internal;

import com.grupob.banquito.contabilidadeod.cierre.EtapaNoDisponibleException;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.recaudacioncobro.grpc.PeticionEjecutarEtapaCierre;
import com.grupob.banquito.recaudacioncobro.grpc.RecaudacionCobroGrpcGrpc;
import com.grupob.banquito.recaudacioncobro.grpc.RespuestaEjecutarEtapaCierre;
import io.grpc.Metadata;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "contabilidadeod.integracion.recaudacioncobro", havingValue = "grpc")
public class RecaudacionCobroGrpcClient implements ConsultaRecaudacionCobro {

    private static final long PLAZO_SEGUNDOS = 120;
    private static final Metadata.Key<String> CABECERA_IDENTIFICACION = Metadata.Key.of("x-identificacion", Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> CABECERA_ROL = Metadata.Key.of("x-rol", Metadata.ASCII_STRING_MARSHALLER);

    private final RecaudacionCobroGrpcGrpc.RecaudacionCobroGrpcBlockingStub stub;

    public RecaudacionCobroGrpcClient(GrpcChannelFactory fabricaCanales) {
        this.stub = RecaudacionCobroGrpcGrpc.newBlockingStub(fabricaCanales.createChannel("recaudacioncobro"));
    }

    @Override
    public ResultadoRecaudacion ejecutarRecaudacion(LocalDate fecha, String usuario) {
        Metadata cabeceras = new Metadata();
        cabeceras.put(CABECERA_IDENTIFICACION, usuario);
        cabeceras.put(CABECERA_ROL, "ANALISTA");
        try {
            RespuestaEjecutarEtapaCierre respuesta = stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(cabeceras))
                    .withDeadlineAfter(PLAZO_SEGUNDOS, TimeUnit.SECONDS)
                    .ejecutarEtapaCierre(PeticionEjecutarEtapaCierre.newBuilder()
                            .setEtapa(TipoEtapa.RECAUDACION.name())
                            .setFecha(fecha.toString())
                            .build());
            return new ResultadoRecaudacion(respuesta.getArchivosProcesados(), respuesta.getRegistrosProcesados(),
                    respuesta.getPagosAplicados(), new BigDecimal(respuesta.getMontoAplicado()), new BigDecimal(respuesta.getMontoRechazado()));
        } catch (StatusRuntimeException | NumberFormatException excepcion) {
            throw new EtapaNoDisponibleException("Recaudación y Cobro no pudo ejecutar la recaudación: " + excepcion.getMessage());
        }
    }
}
