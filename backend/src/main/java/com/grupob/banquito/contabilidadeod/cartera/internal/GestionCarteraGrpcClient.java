package com.grupob.banquito.contabilidadeod.cartera.internal;

import com.grupob.banquito.contabilidadeod.cierre.EtapaNoDisponibleException;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.gestioncartera.grpc.ClasificacionFotografia;
import com.grupob.banquito.gestioncartera.grpc.GestionCarteraGrpcGrpc;
import com.grupob.banquito.gestioncartera.grpc.PeticionEjecutarEtapaCierre;
import com.grupob.banquito.gestioncartera.grpc.PeticionObtenerCorteCartera;
import com.grupob.banquito.gestioncartera.grpc.PeticionRegistrarFotografiaCartera;
import com.grupob.banquito.gestioncartera.grpc.RespuestaRegistrarFotografiaCartera;
import com.grupob.banquito.gestioncartera.grpc.RespuestaEjecutarEtapaCierre;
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
@ConditionalOnProperty(name = "contabilidadeod.integracion.gestioncartera", havingValue = "grpc")
public class GestionCarteraGrpcClient implements ConsultaGestionCartera {

    private static final long PLAZO_SEGUNDOS = 300;
    private static final Metadata.Key<String> CABECERA_IDENTIFICACION = Metadata.Key.of("x-identificacion", Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> CABECERA_ROL = Metadata.Key.of("x-rol", Metadata.ASCII_STRING_MARSHALLER);

    private final GestionCarteraGrpcGrpc.GestionCarteraGrpcBlockingStub stub;

    public GestionCarteraGrpcClient(GrpcChannelFactory fabricaCanales) {
        this.stub = GestionCarteraGrpcGrpc.newBlockingStub(fabricaCanales.createChannel("gestioncartera"));
    }

    @Override
    public DevengoCartera ejecutarDevengo(LocalDate fecha, String usuario) {
        try {
            RespuestaEjecutarEtapaCierre respuesta = conUsuario(usuario).ejecutarEtapaCierre(PeticionEjecutarEtapaCierre.newBuilder()
                    .setEtapa(TipoEtapa.DEVENGO.name())
                    .setFecha(fecha.toString())
                    .build());
            return new DevengoCartera(respuesta.getOperacionesProcesadas(), new BigDecimal(respuesta.getInteresReconocido()),
                    new BigDecimal(respuesta.getInteresCuentasOrden()), new BigDecimal(respuesta.getAjustesDevengo()));
        } catch (StatusRuntimeException | NumberFormatException excepcion) {
            throw new EtapaNoDisponibleException("Gestión de Cartera no pudo ejecutar el devengo: " + excepcion.getMessage());
        }
    }

    @Override
    public List<CorteCartera> obtenerCorte(String usuario) {
        try {
            return conUsuario(usuario).obtenerCorteCartera(PeticionObtenerCorteCartera.getDefaultInstance()).getCortesList().stream()
                    .map(corte -> new CorteCartera(corte.getEstadoCartera(), corte.getOperaciones(), new BigDecimal(corte.getSaldoCapital())))
                    .toList();
        } catch (StatusRuntimeException | NumberFormatException excepcion) {
            throw new EtapaNoDisponibleException("No se pudo obtener el corte de cartera: " + excepcion.getMessage());
        }
    }

    @Override
    public ResultadoFotografia registrarFotografia(LocalDate fecha, List<TramoFotografia> operaciones, String usuario) {
        try {
            RespuestaRegistrarFotografiaCartera respuesta = conUsuario(usuario).registrarFotografiaCartera(
                    PeticionRegistrarFotografiaCartera.newBuilder()
                            .setFechaCorte(fecha.toString())
                            .addAllOperaciones(operaciones.stream()
                                    .map(operacion -> ClasificacionFotografia.newBuilder()
                                            .setIdOperacion(operacion.idOperacion())
                                            .setCodigoTramo(operacion.codigoTramo())
                                            .setValorProvision(operacion.valorProvision().toPlainString())
                                            .build())
                                    .toList())
                            .build());
            return new ResultadoFotografia(respuesta.getOperaciones(), respuesta.getRepetida());
        } catch (StatusRuntimeException excepcion) {
            throw new EtapaNoDisponibleException("Gestión de Cartera no registró la fotografía de cartera: " + excepcion.getMessage());
        }
    }

    private GestionCarteraGrpcGrpc.GestionCarteraGrpcBlockingStub conUsuario(String usuario) {
        Metadata cabeceras = new Metadata();
        cabeceras.put(CABECERA_IDENTIFICACION, usuario);
        cabeceras.put(CABECERA_ROL, "ANALISTA");
        return stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(cabeceras))
                .withDeadlineAfter(PLAZO_SEGUNDOS, TimeUnit.SECONDS);
    }
}
