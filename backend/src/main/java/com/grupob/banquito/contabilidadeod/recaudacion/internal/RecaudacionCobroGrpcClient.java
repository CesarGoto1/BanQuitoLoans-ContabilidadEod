package com.grupob.banquito.contabilidadeod.recaudacion.internal;

import com.grupob.banquito.contabilidadeod.cierre.EtapaNoDisponibleException;
import com.grupob.banquito.recaudacion.grpc.PeticionFechaNegocio;
import com.grupob.banquito.recaudacion.grpc.RecaudacionGrpcGrpc;
import com.grupob.banquito.recaudacion.grpc.RespuestaRecaudacionDia;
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

    private final RecaudacionGrpcGrpc.RecaudacionGrpcBlockingStub stub;

    public RecaudacionCobroGrpcClient(GrpcChannelFactory fabricaCanales) {
        this.stub = RecaudacionGrpcGrpc.newBlockingStub(fabricaCanales.createChannel("recaudacioncobro"));
    }

    @Override
    public ResultadoRecaudacion ejecutarRecaudacion(LocalDate fecha, String usuario) {
        Metadata cabeceras = new Metadata();
        cabeceras.put(CABECERA_IDENTIFICACION, usuario);
        cabeceras.put(CABECERA_ROL, "ANALISTA");
        try {
            RespuestaRecaudacionDia respuesta = stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(cabeceras))
                    .withDeadlineAfter(PLAZO_SEGUNDOS, TimeUnit.SECONDS)
                    .procesarRecaudacionDia(PeticionFechaNegocio.newBuilder().setFechaNegocio(fecha.toString()).build());
            boolean huboArchivo = !respuesta.getNombreArchivo().isBlank();
            int registros = respuesta.getAceptados() + respuesta.getRechazados() + respuesta.getDuplicados();
            BigDecimal montoTotal = respuesta.getMontoTotal().isBlank() ? BigDecimal.ZERO : new BigDecimal(respuesta.getMontoTotal());
            return new ResultadoRecaudacion(huboArchivo ? 1 : 0, registros, respuesta.getAceptados(), montoTotal, BigDecimal.ZERO);
        } catch (StatusRuntimeException excepcion) {
            throw new EtapaNoDisponibleException("Recaudación y Cobro no pudo ejecutar la recaudación: " + excepcion.getMessage());
        } catch (NumberFormatException excepcion) {
            throw new EtapaNoDisponibleException("Recaudación y Cobro no pudo ejecutar la recaudación: " + excepcion.getMessage());
        }
    }
}
