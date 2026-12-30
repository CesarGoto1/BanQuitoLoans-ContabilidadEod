package com.grupob.banquito.contabilidadeod.salud.internal;

import com.grupob.banquito.contabilidadeod.cierre.EtapaNoDisponibleException;
import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import com.grupob.banquito.gestioncartera.grpc.GestionCarteraGrpcGrpc;
import com.grupob.banquito.gestioncartera.grpc.MoraCuota;
import com.grupob.banquito.gestioncartera.grpc.PeticionCambiarEstadoOperacion;
import com.grupob.banquito.gestioncartera.grpc.PeticionListarCuotasVencidas;
import com.grupob.banquito.gestioncartera.grpc.PeticionListarOperacionesConCuotasVencidas;
import com.grupob.banquito.gestioncartera.grpc.PeticionListarOperacionesVigentes;
import com.grupob.banquito.gestioncartera.grpc.PeticionRegistrarMora;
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
public class CarteraCierreGrpcClient implements CarteraCierre {

    private static final long PLAZO_SEGUNDOS = 300;
    private static final Metadata.Key<String> CABECERA_IDENTIFICACION = Metadata.Key.of("x-identificacion", Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> CABECERA_ROL = Metadata.Key.of("x-rol", Metadata.ASCII_STRING_MARSHALLER);

    private final GestionCarteraGrpcGrpc.GestionCarteraGrpcBlockingStub stub;

    public CarteraCierreGrpcClient(GrpcChannelFactory fabricaCanales) {
        this.stub = GestionCarteraGrpcGrpc.newBlockingStub(fabricaCanales.createChannel("gestioncartera"));
    }

    @Override
    public List<OperacionCartera> listarVigentes(String usuario) {
        try {
            return conUsuario(usuario).listarOperacionesVigentes(PeticionListarOperacionesVigentes.getDefaultInstance())
                    .getOperacionesList().stream()
                    .map(operacion -> new OperacionCartera(operacion.getIdOperacion(), operacion.getNumeroOperacion(),
                            EstadoCartera.valueOf(operacion.getEstadoCartera()), operacion.getDiasMora(),
                            monto(operacion.getSaldoCapital()), monto(operacion.getTasaNominal())))
                    .toList();
        } catch (StatusRuntimeException | IllegalArgumentException excepcion) {
            throw new EtapaNoDisponibleException("No se pudieron obtener las operaciones vigentes de Gestión de Cartera: "
                    + excepcion.getMessage());
        }
    }

    @Override
    public List<Integer> listarConCuotasVencidas(LocalDate fecha, String usuario) {
        try {
            return conUsuario(usuario).listarOperacionesConCuotasVencidas(PeticionListarOperacionesConCuotasVencidas.newBuilder()
                            .setFecha(fecha.toString())
                            .build())
                    .getIdsOperacionList();
        } catch (StatusRuntimeException excepcion) {
            throw new EtapaNoDisponibleException("No se pudieron obtener las operaciones con cuotas vencidas: " + excepcion.getMessage());
        }
    }

    @Override
    public List<CuotaVencidaCartera> listarCuotasVencidas(Integer idOperacion, LocalDate fecha, String usuario) {
        try {
            return conUsuario(usuario).listarCuotasVencidas(PeticionListarCuotasVencidas.newBuilder()
                            .setIdOperacion(idOperacion)
                            .setFecha(fecha.toString())
                            .build())
                    .getCuotasList().stream()
                    .map(cuota -> new CuotaVencidaCartera(cuota.getNumeroCuota(), LocalDate.parse(cuota.getFechaVencimiento()),
                            monto(cuota.getCapitalPendiente()), monto(cuota.getMoraAcumulada())))
                    .toList();
        } catch (StatusRuntimeException | IllegalArgumentException excepcion) {
            throw new EtapaNoDisponibleException("No se pudieron obtener las cuotas vencidas de la operación " + idOperacion + ": "
                    + excepcion.getMessage());
        }
    }

    @Override
    public void registrarMora(Integer idOperacion, LocalDate fecha, int diasMora, List<MoraCuotaCartera> moras, String usuario) {
        try {
            conUsuario(usuario).registrarMora(PeticionRegistrarMora.newBuilder()
                    .setIdOperacion(idOperacion)
                    .setFecha(fecha.toString())
                    .setDiasMora(diasMora)
                    .addAllMoras(moras.stream()
                            .map(mora -> MoraCuota.newBuilder()
                                    .setNumeroCuota(mora.numeroCuota())
                                    .setMoraAcumulada(mora.moraAcumulada().toPlainString())
                                    .build())
                            .toList())
                    .build());
        } catch (StatusRuntimeException excepcion) {
            throw new EtapaNoDisponibleException("Gestión de Cartera no registró la mora de la operación " + idOperacion + ": "
                    + excepcion.getMessage());
        }
    }

    @Override
    public void cambiarEstado(Integer idOperacion, EstadoCartera estadoCartera, String motivo, LocalDate fecha, String usuario) {
        try {
            conUsuario(usuario).cambiarEstadoOperacion(PeticionCambiarEstadoOperacion.newBuilder()
                    .setIdOperacion(idOperacion)
                    .setEstadoCartera(estadoCartera.name())
                    .setMotivo(motivo)
                    .setFecha(fecha.toString())
                    .build());
        } catch (StatusRuntimeException excepcion) {
            throw new EtapaNoDisponibleException("Gestión de Cartera no cambió el estado de la operación " + idOperacion + ": "
                    + excepcion.getMessage());
        }
    }

    private BigDecimal monto(String valor) {
        return valor == null || valor.isBlank() ? BigDecimal.ZERO : new BigDecimal(valor);
    }

    private GestionCarteraGrpcGrpc.GestionCarteraGrpcBlockingStub conUsuario(String usuario) {
        Metadata cabeceras = new Metadata();
        cabeceras.put(CABECERA_IDENTIFICACION, usuario);
        cabeceras.put(CABECERA_ROL, "ANALISTA");
        return stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(cabeceras))
                .withDeadlineAfter(PLAZO_SEGUNDOS, TimeUnit.SECONDS);
    }
}
