package com.grupob.banquito.contabilidadeod.salud.internal;

import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import com.grupob.banquito.contabilidadeod.salud.OperacionClasificada;
import com.grupob.banquito.contabilidadeod.salud.SaludCrediticiaNoDisponibleException;
import com.grupob.banquito.saludcrediticia.grpc.DetalleClasificacionResultado;
import com.grupob.banquito.saludcrediticia.grpc.DetalleMoraResultado;
import com.grupob.banquito.saludcrediticia.grpc.OperacionClasificacionEntrada;
import com.grupob.banquito.saludcrediticia.grpc.OperacionMoraEntrada;
import com.grupob.banquito.saludcrediticia.grpc.PeticionClasificarCartera;
import com.grupob.banquito.saludcrediticia.grpc.PeticionListarExpedientesFecha;
import com.grupob.banquito.saludcrediticia.grpc.PeticionProcesarMoraDiaria;
import com.grupob.banquito.saludcrediticia.grpc.RespuestaClasificarCartera;
import com.grupob.banquito.saludcrediticia.grpc.SaludCrediticiaGrpcGrpc;
import io.grpc.Metadata;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "contabilidadeod.integracion.saludcrediticia", havingValue = "grpc")
public class SaludCrediticiaGrpcClient implements ConsultaSaludCrediticia {

    private static final long PLAZO_SEGUNDOS = 120;
    private static final String MOTIVO_CLASIFICACION = "CLASIFICACION";
    private static final Metadata.Key<String> CABECERA_IDENTIFICACION = Metadata.Key.of("x-identificacion", Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> CABECERA_ROL = Metadata.Key.of("x-rol", Metadata.ASCII_STRING_MARSHALLER);

    private final SaludCrediticiaGrpcGrpc.SaludCrediticiaGrpcBlockingStub stub;
    private final CarteraCierre carteraCierre;

    public SaludCrediticiaGrpcClient(GrpcChannelFactory fabricaCanales, CarteraCierre carteraCierre) {
        this.stub = SaludCrediticiaGrpcGrpc.newBlockingStub(fabricaCanales.createChannel("saludcrediticia"));
        this.carteraCierre = carteraCierre;
    }

    @Override
    public ResultadoEtapaSalud ejecutarEtapa(TipoEtapa etapa, LocalDate fecha, String usuario) {
        if (etapa == TipoEtapa.MORA) {
            return procesarMora(fecha, usuario);
        }
        if (etapa == TipoEtapa.CLASIFICACION) {
            return clasificar(fecha, usuario);
        }
        throw new SaludCrediticiaNoDisponibleException("Salud Crediticia no ejecuta la etapa " + etapa + " del cierre.");
    }

    @Override
    public List<OperacionClasificada> listarClasificacion(LocalDate fecha, String usuario) {
        Map<Integer, OperacionCartera> vigentes = vigentes(usuario);
        try {
            return conUsuario(usuario).listarExpedientesPorFecha(PeticionListarExpedientesFecha.newBuilder()
                            .setFechaNegocio(fecha.toString())
                            .build())
                    .getExpedientesList().stream()
                    .filter(expediente -> vigentes.containsKey(expediente.getIdOperacion()))
                    .map(expediente -> {
                        OperacionCartera operacion = vigentes.get(expediente.getIdOperacion());
                        return new OperacionClasificada(operacion.idOperacion(), operacion.numeroOperacion(), operacion.estadoCartera(),
                                expediente.getTramoCodigo(), expediente.getDiasMora(), operacion.saldoCapital(),
                                monto(expediente.getPorcentajeProvision()));
                    })
                    .toList();
        } catch (StatusRuntimeException | NumberFormatException excepcion) {
            throw new SaludCrediticiaNoDisponibleException("No se pudo obtener la clasificación de cartera: " + excepcion.getMessage());
        }
    }

    private ResultadoEtapaSalud procesarMora(LocalDate fecha, String usuario) {
        Map<Integer, OperacionCartera> vigentes = vigentes(usuario);
        List<OperacionEnMora> enMora = new ArrayList<>();
        List<OperacionMoraEntrada> entradas = new ArrayList<>();
        for (Integer idOperacion : carteraCierre.listarConCuotasVencidas(fecha, usuario)) {
            OperacionCartera operacion = vigentes.get(idOperacion);
            if (operacion == null) {
                continue;
            }
            List<CuotaVencidaCartera> cuotas = carteraCierre.listarCuotasVencidas(idOperacion, fecha, usuario);
            int diasMora = CalculoMoraCuotas.diasMora(fecha, cuotas);
            if (cuotas.isEmpty() || diasMora < 1) {
                continue;
            }
            BigDecimal capitalVencido = CalculoMoraCuotas.capitalVencido(cuotas);
            enMora.add(new OperacionEnMora(operacion, cuotas, diasMora));
            if (operacion.estadoCartera() != EstadoCartera.CASTIGADA && capitalVencido.signum() > 0) {
                entradas.add(OperacionMoraEntrada.newBuilder()
                        .setIdOperacion(idOperacion)
                        .setDiasMora(diasMora)
                        .setCapitalVencido(capitalVencido.toPlainString())
                        .setTasaNominal(operacion.tasaNominal().movePointLeft(2).toPlainString())
                        .build());
            }
        }
        Map<Integer, DetalleMoraResultado> detalles = calcularMora(fecha, usuario, entradas);
        BigDecimal moraReconocida = BigDecimal.ZERO.setScale(2);
        BigDecimal moraCuentasOrden = BigDecimal.ZERO.setScale(2);
        List<CambioClasificacion> cambios = new ArrayList<>();
        for (OperacionEnMora pendiente : enMora) {
            OperacionCartera operacion = pendiente.operacion();
            DetalleMoraResultado detalle = detalles.get(operacion.idOperacion());
            List<MoraCuotaCartera> moras = detalle == null ? List.of()
                    : CalculoMoraCuotas.repartir(pendiente.cuotas(), monto(detalle.getInteresMoraDia()));
            carteraCierre.registrarMora(operacion.idOperacion(), fecha, pendiente.diasMora(), moras, usuario);
            BigDecimal moraDia = CalculoMoraCuotas.total(moras);
            if (detalle != null && detalle.getEnCuentasOrden()) {
                moraCuentasOrden = moraCuentasOrden.add(moraDia);
            } else {
                moraReconocida = moraReconocida.add(moraDia);
            }
            if (operacion.estadoCartera() == EstadoCartera.POR_VENCER) {
                cambios.add(new CambioClasificacion(operacion.idOperacion(), operacion.numeroOperacion(), EstadoCartera.POR_VENCER,
                        EstadoCartera.VENCIDA, pendiente.diasMora(), operacion.saldoCapital()));
            }
        }
        return new ResultadoEtapaSalud(enMora.size(), moraReconocida, moraCuentasOrden, cambios);
    }

    private Map<Integer, DetalleMoraResultado> calcularMora(LocalDate fecha, String usuario, List<OperacionMoraEntrada> entradas) {
        if (entradas.isEmpty()) {
            return Map.of();
        }
        try {
            return conUsuario(usuario).procesarMoraDiaria(PeticionProcesarMoraDiaria.newBuilder()
                            .setFechaNegocio(fecha.toString())
                            .setClaveIdempotencia("MORA-" + fecha)
                            .setUsuario(usuario)
                            .addAllOperaciones(entradas)
                            .build())
                    .getDetallesList().stream()
                    .collect(Collectors.toMap(DetalleMoraResultado::getIdOperacion, Function.identity(), (primero, segundo) -> primero));
        } catch (StatusRuntimeException excepcion) {
            throw new SaludCrediticiaNoDisponibleException("Salud Crediticia no pudo calcular la mora del día: " + excepcion.getMessage());
        }
    }

    private ResultadoEtapaSalud clasificar(LocalDate fecha, String usuario) {
        Map<Integer, OperacionCartera> vigentes = vigentes(usuario);
        if (vigentes.isEmpty()) {
            return new ResultadoEtapaSalud(0, BigDecimal.ZERO, BigDecimal.ZERO, List.of());
        }
        RespuestaClasificarCartera respuesta;
        try {
            respuesta = conUsuario(usuario).clasificarCartera(PeticionClasificarCartera.newBuilder()
                    .setFechaNegocio(fecha.toString())
                    .setClaveIdempotencia("CLASIFICACION-" + fecha)
                    .setUsuario(usuario)
                    .addAllOperaciones(vigentes.values().stream()
                            .map(operacion -> OperacionClasificacionEntrada.newBuilder()
                                    .setIdOperacion(operacion.idOperacion())
                                    .setDiasMora(operacion.diasMora())
                                    .setSaldoCapital(operacion.saldoCapital().toPlainString())
                                    .build())
                            .toList())
                    .build());
        } catch (StatusRuntimeException excepcion) {
            throw new SaludCrediticiaNoDisponibleException("Salud Crediticia no pudo clasificar la cartera: " + excepcion.getMessage());
        }
        List<CambioClasificacion> cambios = new ArrayList<>();
        for (DetalleClasificacionResultado detalle : respuesta.getDetallesList()) {
            OperacionCartera operacion = vigentes.get(detalle.getIdOperacion());
            EstadoCartera nuevo = estadoCartera(detalle.getEstadoNuevo());
            if (operacion == null || nuevo == null || operacion.estadoCartera() == nuevo
                    || operacion.estadoCartera() == EstadoCartera.CASTIGADA) {
                continue;
            }
            carteraCierre.cambiarEstado(operacion.idOperacion(), nuevo, MOTIVO_CLASIFICACION, fecha, usuario);
            cambios.add(new CambioClasificacion(operacion.idOperacion(), operacion.numeroOperacion(), operacion.estadoCartera(), nuevo,
                    detalle.getDiasMora(), operacion.saldoCapital()));
        }
        return new ResultadoEtapaSalud(respuesta.getOperacionesProcesadas(), BigDecimal.ZERO, BigDecimal.ZERO, cambios);
    }

    private Map<Integer, OperacionCartera> vigentes(String usuario) {
        Map<Integer, OperacionCartera> vigentes = new HashMap<>();
        for (OperacionCartera operacion : carteraCierre.listarVigentes(usuario)) {
            vigentes.put(operacion.idOperacion(), operacion);
        }
        return vigentes;
    }

    private EstadoCartera estadoCartera(String estadoSalud) {
        return switch (estadoSalud) {
            case "AL_DIA", "REGULARIZADO" -> EstadoCartera.POR_VENCER;
            case "EN_MORA" -> EstadoCartera.VENCIDA;
            case "EN_LITIGIO" -> EstadoCartera.EN_LITIGIO;
            case "CASTIGADO" -> EstadoCartera.CASTIGADA;
            default -> null;
        };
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

    private record OperacionEnMora(OperacionCartera operacion, List<CuotaVencidaCartera> cuotas, int diasMora) {
    }
}
