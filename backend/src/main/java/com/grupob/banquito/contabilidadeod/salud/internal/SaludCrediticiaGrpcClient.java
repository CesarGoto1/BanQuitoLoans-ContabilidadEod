package com.grupob.banquito.contabilidadeod.salud.internal;

import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import com.grupob.banquito.contabilidadeod.salud.OperacionClasificada;
import com.grupob.banquito.contabilidadeod.salud.SaludCrediticiaNoDisponibleException;
import com.grupob.banquito.gestioncartera.grpc.CuotaVencida;
import com.grupob.banquito.gestioncartera.grpc.GestionCarteraGrpcGrpc;
import com.grupob.banquito.gestioncartera.grpc.MoraCuota;
import com.grupob.banquito.gestioncartera.grpc.Operacion;
import com.grupob.banquito.gestioncartera.grpc.PeticionCambiarEstadoOperacion;
import com.grupob.banquito.gestioncartera.grpc.PeticionListarCuotasVencidas;
import com.grupob.banquito.gestioncartera.grpc.PeticionListarOperacionesConCuotasVencidas;
import com.grupob.banquito.gestioncartera.grpc.PeticionListarOperacionesVigentes;
import com.grupob.banquito.gestioncartera.grpc.PeticionObtenerSaldoOperacion;
import com.grupob.banquito.gestioncartera.grpc.PeticionRegistrarMora;
import com.grupob.banquito.saludcrediticia.grpc.DetalleClasificacionResultado;
import com.grupob.banquito.saludcrediticia.grpc.DetalleMoraResultado;
import com.grupob.banquito.saludcrediticia.grpc.OperacionClasificacionEntrada;
import com.grupob.banquito.saludcrediticia.grpc.OperacionMoraEntrada;
import com.grupob.banquito.saludcrediticia.grpc.PeticionClasificarCartera;
import com.grupob.banquito.saludcrediticia.grpc.PeticionListarExpedientesFecha;
import com.grupob.banquito.saludcrediticia.grpc.PeticionProcesarMoraDiaria;
import com.grupob.banquito.saludcrediticia.grpc.RespuestaClasificarCartera;
import com.grupob.banquito.saludcrediticia.grpc.RespuestaProcesarMoraDiaria;
import com.grupob.banquito.saludcrediticia.grpc.SaludCrediticiaGrpcGrpc;
import io.grpc.Metadata;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.AbstractStub;
import io.grpc.stub.MetadataUtils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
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

    private static final long PLAZO_SEGUNDOS = 300;
    private static final Metadata.Key<String> CABECERA_IDENTIFICACION = Metadata.Key.of("x-identificacion", Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> CABECERA_ROL = Metadata.Key.of("x-rol", Metadata.ASCII_STRING_MARSHALLER);

    private final SaludCrediticiaGrpcGrpc.SaludCrediticiaGrpcBlockingStub salud;
    private final GestionCarteraGrpcGrpc.GestionCarteraGrpcBlockingStub cartera;

    public SaludCrediticiaGrpcClient(GrpcChannelFactory fabricaCanales) {
        this.salud = SaludCrediticiaGrpcGrpc.newBlockingStub(fabricaCanales.createChannel("saludcrediticia"));
        this.cartera = GestionCarteraGrpcGrpc.newBlockingStub(fabricaCanales.createChannel("gestioncartera"));
    }

    @Override
    public ResultadoEtapaSalud ejecutarEtapa(TipoEtapa etapa, LocalDate fecha, String usuario) {
        try {
            return switch (etapa) {
                case MORA -> procesarMora(fecha, usuario);
                case CLASIFICACION -> clasificar(fecha, usuario);
                default -> throw new IllegalArgumentException("Salud Crediticia no ejecuta la etapa " + etapa + ".");
            };
        } catch (StatusRuntimeException | IllegalArgumentException excepcion) {
            throw new SaludCrediticiaNoDisponibleException("Salud Crediticia no pudo ejecutar la etapa " + etapa + ": " + excepcion.getMessage());
        }
    }

    @Override
    public List<OperacionClasificada> listarClasificacion(LocalDate fecha, String usuario) {
        try {
            Map<Integer, Operacion> operaciones = operacionesVigentes(usuario);
            return conUsuario(salud, usuario).listarExpedientesPorFecha(PeticionListarExpedientesFecha.newBuilder()
                            .setFechaNegocio(fecha.toString())
                            .build())
                    .getExpedientesList().stream()
                    .filter(expediente -> operaciones.containsKey(expediente.getIdOperacion()))
                    .map(expediente -> {
                        Operacion operacion = operaciones.get(expediente.getIdOperacion());
                        return new OperacionClasificada(operacion.getIdOperacion(), operacion.getNumeroOperacion(),
                                EstadoCartera.valueOf(operacion.getEstadoCartera()), expediente.getTramoCodigo(), expediente.getDiasMora(),
                                monto(operacion.getSaldoCapital()), monto(expediente.getPorcentajeProvision()));
                    })
                    .toList();
        } catch (StatusRuntimeException | IllegalArgumentException excepcion) {
            throw new SaludCrediticiaNoDisponibleException("No se pudo obtener la clasificación de cartera: " + excepcion.getMessage());
        }
    }

    private ResultadoEtapaSalud procesarMora(LocalDate fecha, String usuario) {
        List<Integer> ids = conUsuario(cartera, usuario).listarOperacionesConCuotasVencidas(PeticionListarOperacionesConCuotasVencidas
                .newBuilder().setFecha(fecha.toString()).build()).getIdsOperacionList();
        Map<Integer, List<CuotaVencida>> cuotasPorOperacion = new HashMap<>();
        Map<Integer, Integer> diasPorOperacion = new HashMap<>();
        List<OperacionMoraEntrada> entradas = new ArrayList<>();
        for (Integer idOperacion : ids) {
            Operacion operacion = conUsuario(cartera, usuario).obtenerSaldoOperacion(PeticionObtenerSaldoOperacion.newBuilder()
                    .setIdOperacion(idOperacion).build()).getOperacion();
            List<CuotaVencida> cuotas = conUsuario(cartera, usuario).listarCuotasVencidas(PeticionListarCuotasVencidas.newBuilder()
                    .setIdOperacion(idOperacion).setFecha(fecha.toString()).build()).getCuotasList();
            if (cuotas.isEmpty()) {
                continue;
            }
            LocalDate masAntigua = cuotas.stream().map(cuota -> LocalDate.parse(cuota.getFechaVencimiento()))
                    .min(Comparator.naturalOrder()).orElse(fecha);
            int diasMora = (int) ChronoUnit.DAYS.between(masAntigua, fecha);
            BigDecimal capitalVencido = cuotas.stream().map(cuota -> monto(cuota.getCapitalPendiente()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            cuotasPorOperacion.put(idOperacion, cuotas);
            diasPorOperacion.put(idOperacion, diasMora);
            entradas.add(OperacionMoraEntrada.newBuilder()
                    .setIdOperacion(idOperacion)
                    .setDiasMora(diasMora)
                    .setCapitalVencido(capitalVencido.toPlainString())
                    .setTasaNominal(new BigDecimal(operacion.getTasaNominal()).movePointLeft(2).toPlainString())
                    .build());
        }
        if (entradas.isEmpty()) {
            return new ResultadoEtapaSalud(0, BigDecimal.ZERO, BigDecimal.ZERO, List.of());
        }
        RespuestaProcesarMoraDiaria respuesta = conUsuario(salud, usuario).procesarMoraDiaria(PeticionProcesarMoraDiaria.newBuilder()
                .setFechaNegocio(fecha.toString())
                .setClaveIdempotencia("MORA-" + fecha)
                .setUsuario(usuario)
                .addAllOperaciones(entradas)
                .build());
        BigDecimal moraReconocida = BigDecimal.ZERO;
        BigDecimal moraCuentasOrden = BigDecimal.ZERO;
        for (DetalleMoraResultado detalle : respuesta.getDetallesList()) {
            BigDecimal moraDia = monto(detalle.getInteresMoraDia());
            if (detalle.getEnCuentasOrden()) {
                moraCuentasOrden = moraCuentasOrden.add(moraDia);
            } else {
                moraReconocida = moraReconocida.add(moraDia);
            }
            conUsuario(cartera, usuario).registrarMora(PeticionRegistrarMora.newBuilder()
                    .setIdOperacion(detalle.getIdOperacion())
                    .setFecha(fecha.toString())
                    .setDiasMora(diasPorOperacion.getOrDefault(detalle.getIdOperacion(), detalle.getDiasMora()))
                    .addAllMoras(repartirMora(cuotasPorOperacion.getOrDefault(detalle.getIdOperacion(), List.of()), moraDia))
                    .build());
        }
        return new ResultadoEtapaSalud(respuesta.getOperacionesProcesadas(), moraReconocida, moraCuentasOrden, List.of());
    }

    private List<MoraCuota> repartirMora(List<CuotaVencida> cuotas, BigDecimal moraDia) {
        BigDecimal capitalTotal = cuotas.stream().map(cuota -> monto(cuota.getCapitalPendiente())).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<MoraCuota> moras = new ArrayList<>();
        BigDecimal repartido = BigDecimal.ZERO;
        for (int indice = 0; indice < cuotas.size(); indice++) {
            CuotaVencida cuota = cuotas.get(indice);
            BigDecimal parte;
            if (indice == cuotas.size() - 1) {
                parte = moraDia.subtract(repartido);
            } else if (capitalTotal.signum() == 0) {
                parte = moraDia.divide(BigDecimal.valueOf(cuotas.size()), 6, RoundingMode.HALF_UP);
            } else {
                parte = moraDia.multiply(monto(cuota.getCapitalPendiente())).divide(capitalTotal, 6, RoundingMode.HALF_UP);
            }
            repartido = repartido.add(parte);
            moras.add(MoraCuota.newBuilder()
                    .setNumeroCuota(cuota.getNumeroCuota())
                    .setMoraAcumulada(monto(cuota.getMoraAcumulada()).add(parte).toPlainString())
                    .build());
        }
        return moras;
    }

    private ResultadoEtapaSalud clasificar(LocalDate fecha, String usuario) {
        Map<Integer, Operacion> operaciones = operacionesVigentes(usuario);
        if (operaciones.isEmpty()) {
            return new ResultadoEtapaSalud(0, BigDecimal.ZERO, BigDecimal.ZERO, List.of());
        }
        RespuestaClasificarCartera respuesta = conUsuario(salud, usuario).clasificarCartera(PeticionClasificarCartera.newBuilder()
                .setFechaNegocio(fecha.toString())
                .setClaveIdempotencia("CLASIFICACION-" + fecha)
                .setUsuario(usuario)
                .addAllOperaciones(operaciones.values().stream()
                        .map(operacion -> OperacionClasificacionEntrada.newBuilder()
                                .setIdOperacion(operacion.getIdOperacion())
                                .setDiasMora(operacion.getDiasMora())
                                .setSaldoCapital(operacion.getSaldoCapital())
                                .build())
                        .toList())
                .build());
        List<CambioClasificacion> cambios = new ArrayList<>();
        for (DetalleClasificacionResultado detalle : respuesta.getDetallesList()) {
            Operacion operacion = operaciones.get(detalle.getIdOperacion());
            if (operacion == null) {
                continue;
            }
            EstadoCartera anterior = EstadoCartera.valueOf(operacion.getEstadoCartera());
            EstadoCartera nuevo = estadoCartera(detalle.getEstadoNuevo(), anterior);
            if (nuevo == anterior) {
                continue;
            }
            conUsuario(cartera, usuario).cambiarEstadoOperacion(PeticionCambiarEstadoOperacion.newBuilder()
                    .setIdOperacion(operacion.getIdOperacion())
                    .setEstadoCartera(nuevo.name())
                    .setMotivo("Clasificación diaria: tramo " + detalle.getTramoCodigo() + ", " + detalle.getDiasMora() + " días de mora")
                    .setFecha(fecha.toString())
                    .build());
            cambios.add(new CambioClasificacion(operacion.getIdOperacion(), operacion.getNumeroOperacion(), anterior, nuevo,
                    detalle.getDiasMora(), monto(operacion.getSaldoCapital())));
        }
        return new ResultadoEtapaSalud(respuesta.getOperacionesProcesadas(), BigDecimal.ZERO, BigDecimal.ZERO, cambios);
    }

    private EstadoCartera estadoCartera(String estadoSalud, EstadoCartera actual) {
        return switch (estadoSalud) {
            case "AL_DIA", "REGULARIZADO" -> EstadoCartera.POR_VENCER;
            case "EN_MORA" -> EstadoCartera.VENCIDA;
            case "EN_LITIGIO" -> EstadoCartera.EN_LITIGIO;
            case "CASTIGADO" -> EstadoCartera.CASTIGADA;
            default -> actual;
        };
    }

    private Map<Integer, Operacion> operacionesVigentes(String usuario) {
        return conUsuario(cartera, usuario).listarOperacionesVigentes(PeticionListarOperacionesVigentes.getDefaultInstance())
                .getOperacionesList().stream()
                .collect(Collectors.toMap(Operacion::getIdOperacion, Function.identity(), (primera, segunda) -> primera,
                        LinkedHashMap::new));
    }

    private BigDecimal monto(String valor) {
        return valor == null || valor.isBlank() ? BigDecimal.ZERO : new BigDecimal(valor);
    }

    private <T extends AbstractStub<T>> T conUsuario(T stub, String usuario) {
        Metadata cabeceras = new Metadata();
        cabeceras.put(CABECERA_IDENTIFICACION, usuario);
        cabeceras.put(CABECERA_ROL, "ANALISTA");
        return stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(cabeceras))
                .withDeadlineAfter(PLAZO_SEGUNDOS, TimeUnit.SECONDS);
    }
}
