package com.grupob.banquito.contabilidadeod.salud.internal;

import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import com.grupob.banquito.contabilidadeod.salud.OperacionClasificada;
import com.grupob.banquito.contabilidadeod.salud.SaludCrediticiaNoDisponibleException;
import com.grupob.banquito.saludcrediticia.grpc.PeticionEjecutarEtapaCierre;
import com.grupob.banquito.saludcrediticia.grpc.PeticionListarClasificacionCartera;
import com.grupob.banquito.saludcrediticia.grpc.RespuestaEjecutarEtapaCierre;
import com.grupob.banquito.saludcrediticia.grpc.SaludCrediticiaGrpcGrpc;
import io.grpc.Metadata;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "contabilidadeod.integracion.saludcrediticia", havingValue = "grpc")
public class SaludCrediticiaGrpcClient implements ConsultaSaludCrediticia {

    private static final long PLAZO_SEGUNDOS = 60;
    private static final Metadata.Key<String> CABECERA_IDENTIFICACION = Metadata.Key.of("x-identificacion", Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> CABECERA_ROL = Metadata.Key.of("x-rol", Metadata.ASCII_STRING_MARSHALLER);

    private final SaludCrediticiaGrpcGrpc.SaludCrediticiaGrpcBlockingStub stub;

    public SaludCrediticiaGrpcClient(GrpcChannelFactory fabricaCanales) {
        this.stub = SaludCrediticiaGrpcGrpc.newBlockingStub(fabricaCanales.createChannel("saludcrediticia"));
    }

    @Override
    public ResultadoEtapaSalud ejecutarEtapa(TipoEtapa etapa, LocalDate fecha, String usuario) {
        try {
            RespuestaEjecutarEtapaCierre respuesta = conUsuario(usuario).ejecutarEtapaCierre(PeticionEjecutarEtapaCierre.newBuilder()
                    .setEtapa(etapa.name())
                    .setFecha(fecha.toString())
                    .build());
            return new ResultadoEtapaSalud(respuesta.getOperacionesProcesadas(), monto(respuesta.getMoraReconocida()),
                    monto(respuesta.getMoraCuentasOrden()), respuesta.getCambiosList().stream()
                            .map(cambio -> new CambioClasificacion(cambio.getIdOperacion(), cambio.getNumeroOperacion(),
                                    EstadoCartera.valueOf(cambio.getEstadoAnterior()), EstadoCartera.valueOf(cambio.getEstadoNuevo()),
                                    cambio.getDiasMora(), monto(cambio.getSaldoCapital())))
                            .toList());
        } catch (StatusRuntimeException | IllegalArgumentException excepcion) {
            throw new SaludCrediticiaNoDisponibleException("Salud Crediticia no pudo ejecutar la etapa " + etapa + ": " + excepcion.getMessage());
        }
    }

    @Override
    public List<OperacionClasificada> listarClasificacion(LocalDate fecha, String usuario) {
        try {
            return conUsuario(usuario).listarClasificacionCartera(PeticionListarClasificacionCartera.newBuilder()
                            .setFecha(fecha.toString())
                            .build())
                    .getOperacionesList().stream()
                    .map(operacion -> new OperacionClasificada(operacion.getIdOperacion(), operacion.getNumeroOperacion(),
                            EstadoCartera.valueOf(operacion.getEstadoCartera()), operacion.getCodigoTramo(), operacion.getDiasMora(),
                            monto(operacion.getSaldoCapital()), monto(operacion.getPorcentajeProvision())))
                    .toList();
        } catch (StatusRuntimeException | IllegalArgumentException excepcion) {
            throw new SaludCrediticiaNoDisponibleException("No se pudo obtener la clasificación de cartera: " + excepcion.getMessage());
        }
    }

    private BigDecimal monto(String valor) {
        return valor == null || valor.isBlank() ? BigDecimal.ZERO : new BigDecimal(valor);
    }

    private SaludCrediticiaGrpcGrpc.SaludCrediticiaGrpcBlockingStub conUsuario(String usuario) {
        Metadata cabeceras = new Metadata();
        cabeceras.put(CABECERA_IDENTIFICACION, usuario);
        cabeceras.put(CABECERA_ROL, "ANALISTA");
        return stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(cabeceras))
                .withDeadlineAfter(PLAZO_SEGUNDOS, TimeUnit.SECONDS);
    }
}
